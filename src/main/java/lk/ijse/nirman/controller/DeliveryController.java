package lk.ijse.nirman.controller;

import java.net.URL;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import lk.ijse.nirman.dao.DeliveryDAO;
import lk.ijse.nirman.dto.DeliveryDTO;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SessionManager;

public class DeliveryController implements Initializable {

    // header (same ids as the other pages)
    @FXML private VBox mainContent;
    @FXML private HBox headerBox;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;
    @FXML private Button topLogoutBtn;

    // cards
    @FXML private Label totalLabel;
    @FXML private Label scheduledLabel;
    @FXML private Label transitLabel;
    @FXML private Label deliveredLabel;
    @FXML private Label cancelledLabel;

    // toolbar
    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterStatusComboBox;
    @FXML private Button refreshBtn;

    // table
    @FXML private TableView<DeliveryDTO> deliveryTable;
    @FXML private TableColumn<DeliveryDTO, Integer> colId;
    @FXML private TableColumn<DeliveryDTO, String> colOrder;
    @FXML private TableColumn<DeliveryDTO, String> colCustomer;
    @FXML private TableColumn<DeliveryDTO, String> colAddress;
    @FXML private TableColumn<DeliveryDTO, Double> colCharge;
    @FXML private TableColumn<DeliveryDTO, LocalDate> colScheduled;
    @FXML private TableColumn<DeliveryDTO, LocalDate> colDelivered;
    @FXML private TableColumn<DeliveryDTO, String> colStatus;
    @FXML private Label tableInfoLabel;

    // form
    @FXML private TextField deliveryIdField;
    @FXML private ComboBox<String> orderComboBox;
    @FXML private TextField addressField;
    @FXML private TextField chargeField;
    @FXML private DatePicker scheduledPicker;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private Button saveBtn;
    @FXML private Button updateBtn;
    @FXML private Button deliveredBtn;
    @FXML private Button deleteBtn;
    @FXML private Button clearBtn;

    private static final String ALL_STATUSES = "All Status";
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

    private final DeliveryDAO deliveryDAO = new DeliveryDAO();
    private final ObservableList<DeliveryDTO> list = FXCollections.observableArrayList();
    private final Map<String, DeliveryDTO> orderOptions = new LinkedHashMap<>();

    private DeliveryDTO selected;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        String username = SessionManager.getCurrentUsername();
        usernameLabel.setText(username == null ? "Guest" : username);
        roleLabel.setText(lk.ijse.nirman.util.UserRole.currentDisplayName());

        setupTable();
        setupCombos();

        searchField.textProperty().addListener((o, a, b) -> loadTable());
        filterStatusComboBox.valueProperty().addListener((o, a, b) -> loadTable());
        orderComboBox.valueProperty().addListener((o, a, b) -> fillAddressFromOrder());

        loadTable();
        clearForm();
    }

    // ================= SETUP =================

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("deliveryId"));
        colOrder.setCellValueFactory(new PropertyValueFactory<>("orderCode"));
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        colCharge.setCellValueFactory(new PropertyValueFactory<>("charge"));
        colScheduled.setCellValueFactory(new PropertyValueFactory<>("scheduledDate"));
        colDelivered.setCellValueFactory(new PropertyValueFactory<>("deliveredDate"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        colCharge.setCellFactory(c -> new TableCell<DeliveryDTO, Double>() {
            @Override
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : MONEY.format(v));
            }
        });

        colStatus.setCellFactory(c -> new TableCell<DeliveryDTO, String>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                    setGraphic(null);
                    return;
                }
                badge.setText(s);
                badge.getStyleClass().setAll("status-badge", badgeStyle(s));
                setGraphic(badge);
            }
        });

        deliveryTable.setFixedCellSize(44);
        deliveryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        deliveryTable.setItems(list);
        deliveryTable.setPlaceholder(new Label("No deliveries found"));
        deliveryTable.getSelectionModel().selectedItemProperty().addListener((o, a, d) -> {
            if (d != null) {
                showDelivery(d);
            }
        });
    }

    private void setupCombos() {
        filterStatusComboBox.setItems(FXCollections.observableArrayList(
                ALL_STATUSES, DeliveryDAO.SCHEDULED, DeliveryDAO.IN_TRANSIT,
                DeliveryDAO.DELIVERED, DeliveryDAO.CANCELLED));
        filterStatusComboBox.getSelectionModel().selectFirst();

        statusComboBox.setItems(FXCollections.observableArrayList(
                DeliveryDAO.SCHEDULED, DeliveryDAO.IN_TRANSIT,
                DeliveryDAO.DELIVERED, DeliveryDAO.CANCELLED));
    }

    private String badgeStyle(String status) {
        switch (status) {
            case DeliveryDAO.DELIVERED:
                return "status-in-stock";
            case DeliveryDAO.CANCELLED:
                return "status-out-of-stock";
            default:
                return "status-low-stock";
        }
    }

    // ================= LOAD =================

    private void loadTable() {
        if (deliveryTable == null) {
            return;
        }
        try {
            String status = filterStatusComboBox.getValue();
            if (status == null || ALL_STATUSES.equals(status)) {
                status = null;
            }
            int keepId = selected == null ? -1 : selected.getDeliveryId();
            list.setAll(deliveryDAO.search(searchField.getText(), status));
            tableInfoLabel.setText("Showing " + list.size() + " entries");
            updateCards();

            if (keepId > 0) {
                for (DeliveryDTO d : list) {
                    if (d.getDeliveryId() == keepId) {
                        deliveryTable.getSelectionModel().select(d);
                        break;
                    }
                }
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    /** Cards always count every delivery, whatever the filters say. */
    private void updateCards() throws SQLException {
        int total = 0, sched = 0, transit = 0, done = 0, cancelled = 0;
        for (DeliveryDTO d : deliveryDAO.search(null, null)) {
            total++;
            switch (d.getStatus() == null ? "" : d.getStatus()) {
                case DeliveryDAO.SCHEDULED: sched++; break;
                case DeliveryDAO.IN_TRANSIT: transit++; break;
                case DeliveryDAO.DELIVERED: done++; break;
                case DeliveryDAO.CANCELLED: cancelled++; break;
                default: break;
            }
        }
        totalLabel.setText(String.valueOf(total));
        scheduledLabel.setText(String.valueOf(sched));
        transitLabel.setText(String.valueOf(transit));
        deliveredLabel.setText(String.valueOf(done));
        cancelledLabel.setText(String.valueOf(cancelled));
    }

    private void loadOrderOptions() {
        orderOptions.clear();
        try {
            for (DeliveryDTO o : deliveryDAO.getOrdersWithoutDelivery()) {
                orderOptions.put(orderLabel(o), o);
            }
        } catch (SQLException e) {
            showDbError(e);
        }
        orderComboBox.setItems(FXCollections.observableArrayList(orderOptions.keySet()));
    }

    private String orderLabel(DeliveryDTO o) {
        return o.getOrderCode() + " - " + (o.getCustomerName() == null ? "Unknown" : o.getCustomerName());
    }

    private void fillAddressFromOrder() {
        if (selected != null) {
            return; // editing: keep the saved address
        }
        DeliveryDTO o = orderOptions.get(orderComboBox.getValue());
        if (o != null && o.getAddress() != null) {
            addressField.setText(o.getAddress());
        }
    }

    // ================= FORM =================

    private void showDelivery(DeliveryDTO d) {
        selected = d;
        deliveryIdField.setText(String.valueOf(d.getDeliveryId()));

        // the order of an existing delivery is fixed
        String label = orderLabel(d);
        orderComboBox.setItems(FXCollections.observableArrayList(label));
        orderComboBox.getSelectionModel().select(label);
        orderComboBox.setDisable(true);

        addressField.setText(d.getAddress());
        chargeField.setText(String.valueOf(d.getCharge()));
        scheduledPicker.setValue(d.getScheduledDate());
        statusComboBox.setValue(d.getStatus());
        setButtons(true);
    }

    private void clearForm() {
        selected = null;
        deliveryTable.getSelectionModel().clearSelection();
        deliveryIdField.setText("(auto)");
        orderComboBox.setDisable(false);
        loadOrderOptions();
        orderComboBox.getSelectionModel().clearSelection();
        addressField.clear();
        chargeField.setText("0");
        scheduledPicker.setValue(LocalDate.now().plusDays(1));
        statusComboBox.setValue(DeliveryDAO.SCHEDULED);
        setButtons(false);
    }

    private void setButtons(boolean editing) {
        saveBtn.setDisable(editing);
        updateBtn.setDisable(!editing);
        deliveredBtn.setDisable(!editing);
        deleteBtn.setDisable(!editing);
    }

    /** Validates the form; returns null (after showing a message) when something is wrong. */
    private DeliveryDTO readForm() {
        DeliveryDTO d = new DeliveryDTO();

        if (selected == null) {
            DeliveryDTO order = orderOptions.get(orderComboBox.getValue());
            if (order == null) {
                warn("Please select an order.");
                return null;
            }
            d.setOrderId(order.getOrderId());
        } else {
            d.setDeliveryId(selected.getDeliveryId());
            d.setOrderId(selected.getOrderId());
        }

        String address = addressField.getText().trim();
        if (address.isEmpty()) {
            warn("Delivery address is required.");
            return null;
        }
        d.setAddress(address);

        try {
            double charge = Double.parseDouble(chargeField.getText().trim().replace(",", ""));
            if (charge < 0) {
                warn("Delivery charge cannot be negative.");
                return null;
            }
            d.setCharge(charge);
        } catch (NumberFormatException e) {
            warn("Delivery charge must be a number.");
            return null;
        }

        LocalDate scheduled = scheduledPicker.getValue();
        if (scheduled == null) {
            warn("Please choose a scheduled date.");
            return null;
        }
        if (selected == null && scheduled.isBefore(LocalDate.now())) {
            warn("Scheduled date cannot be in the past.");
            return null;
        }
        d.setScheduledDate(scheduled);

        String status = statusComboBox.getValue();
        if (status == null) {
            warn("Please choose a status.");
            return null;
        }
        d.setStatus(status);

        if (DeliveryDAO.DELIVERED.equals(status)) {
            LocalDate old = selected == null ? null : selected.getDeliveredDate();
            d.setDeliveredDate(old != null ? old : LocalDate.now());
        } else {
            d.setDeliveredDate(null);
        }
        return d;
    }

    // ================= ACTIONS =================

    @FXML
    void clickSave(ActionEvent event) {
        DeliveryDTO d = readForm();
        if (d == null) {
            return;
        }
        try {
            if (deliveryDAO.save(d)) {
                info("Delivery saved.");
                clearForm();
                loadTable();
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    @FXML
    void clickUpdate(ActionEvent event) {
        if (selected == null) {
            warn("Select a delivery from the table first.");
            return;
        }
        DeliveryDTO d = readForm();
        if (d == null) {
            return;
        }
        try {
            if (deliveryDAO.update(d)) {
                info("Delivery updated.");
                clearForm();
                loadTable();
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    @FXML
    void clickMarkDelivered(ActionEvent event) {
        if (selected == null) {
            warn("Select a delivery from the table first.");
            return;
        }
        if (DeliveryDAO.CANCELLED.equals(selected.getStatus())) {
            warn("A cancelled delivery cannot be marked as delivered.");
            return;
        }
        statusComboBox.setValue(DeliveryDAO.DELIVERED);
        clickUpdate(event);
    }

    @FXML
    void clickDelete(ActionEvent event) {
        if (selected == null) {
            warn("Select a delivery from the table first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete delivery #" + selected.getDeliveryId() + " for " + selected.getOrderCode() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Delete Delivery");
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            if (deliveryDAO.delete(selected.getDeliveryId())) {
                clearForm();
                loadTable();
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    @FXML
    void clickClear(ActionEvent event) {
        clearForm();
    }

    @FXML
    void clickRefresh(ActionEvent event) {
        searchField.clear();
        filterStatusComboBox.getSelectionModel().selectFirst();
        clearForm();
        loadTable();
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }

    // ================= ALERTS =================

    private void showDbError(SQLException e) {
        e.printStackTrace();
        alert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
    }

    private void warn(String msg) {
        alert(Alert.AlertType.WARNING, "Delivery", msg);
    }

    private void info(String msg) {
        alert(Alert.AlertType.INFORMATION, "Delivery", msg);
    }

    private void alert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}
