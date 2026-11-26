package lk.ijse.nirman.controller;

import java.net.URL;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import lk.ijse.nirman.dao.CategoryDAO;
import lk.ijse.nirman.dao.FurnitureDAO;
import lk.ijse.nirman.dao.InventoryDAO;
import lk.ijse.nirman.dto.FurnitureDTO;
import lk.ijse.nirman.dto.InventoryMovementDTO;
import lk.ijse.nirman.model.Category;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SessionManager;

public class InventoryController implements Initializable {

    // ---------- header (same ids as the Furniture page) ----------
    @FXML private VBox mainContent;
    @FXML private HBox headerBox;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;
    @FXML private Button topLogoutBtn;

    // ---------- summary cards ----------
    @FXML private Label totalItemsLabel;
    @FXML private Label totalUnitsLabel;
    @FXML private Label stockValueLabel;
    @FXML private Label lowStockLabel;
    @FXML private Label outOfStockLabel;

    // ---------- toolbar ----------
    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterCategoryComboBox;
    @FXML private ComboBox<String> filterLevelComboBox;
    @FXML private Button refreshBtn;

    // ---------- stock table ----------
    @FXML private TableView<FurnitureDTO> inventoryTable;
    @FXML private TableColumn<FurnitureDTO, String> colCode;
    @FXML private TableColumn<FurnitureDTO, String> colName;
    @FXML private TableColumn<FurnitureDTO, String> colCategory;
    @FXML private TableColumn<FurnitureDTO, String> colBrand;
    @FXML private TableColumn<FurnitureDTO, Integer> colQty;
    @FXML private TableColumn<FurnitureDTO, Integer> colReorder;
    @FXML private TableColumn<FurnitureDTO, Double> colCost;
    @FXML private TableColumn<FurnitureDTO, FurnitureDTO> colValue;
    @FXML private TableColumn<FurnitureDTO, FurnitureDTO> colLevel;
    @FXML private Label tableInfoLabel;
    @FXML private Label alertLabel;

    // ---------- adjust panel ----------
    @FXML private Label selectedItemLabel;
    @FXML private ComboBox<String> adjustTypeComboBox;
    @FXML private Label qtyFieldLabel;
    @FXML private TextField adjustQtyField;
    @FXML private TextField reasonField;
    @FXML private TextField reorderField;
    @FXML private Button saveReorderBtn;
    @FXML private Button applyBtn;
    @FXML private Button clearBtn;

    // ---------- history ----------
    @FXML private TableView<InventoryMovementDTO> historyTable;
    @FXML private TableColumn<InventoryMovementDTO, String> colHDate;
    @FXML private TableColumn<InventoryMovementDTO, String> colHType;
    @FXML private TableColumn<InventoryMovementDTO, Integer> colHChange;
    @FXML private TableColumn<InventoryMovementDTO, Integer> colHAfter;
    @FXML private TableColumn<InventoryMovementDTO, String> colHReason;

    // ---------- constants / state ----------
    private static final String ALL_CATEGORIES = "All Categories";
    private static final String LEVEL_ALL = "All Stock";
    private static final String LEVEL_IN = "In Stock";
    private static final String LEVEL_LOW = "Low Stock";
    private static final String LEVEL_OUT = "Out of Stock";

    private static final String ACTION_IN = "Stock In (add)";
    private static final String ACTION_OUT = "Stock Out (remove)";
    private static final String ACTION_SET = "Set Quantity (stock count)";

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.##");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final FurnitureDAO furnitureDAO = new FurnitureDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final InventoryDAO inventoryDAO = new InventoryDAO();

    private final ObservableList<FurnitureDTO> stockList = FXCollections.observableArrayList();
    private final ObservableList<InventoryMovementDTO> historyList = FXCollections.observableArrayList();
    private final Map<String, Integer> categoryIds = new LinkedHashMap<>();

    private FurnitureDTO selected;

    // ================= INITIALIZE =================

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showLoggedInUser();
        setupStockTable();
        setupHistoryTable();
        setupCombos();
        setupListeners();
        loadTable();
        clearForm();
    }

    private void showLoggedInUser() {
        String username = SessionManager.getCurrentUsername();
        usernameLabel.setText(username == null ? "Guest" : username);
        roleLabel.setText(lk.ijse.nirman.util.UserRole.currentDisplayName());
    }

    // ================= TABLES =================

    private void setupStockTable() {
        colCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colBrand.setCellValueFactory(new PropertyValueFactory<>("brand"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colReorder.setCellValueFactory(new PropertyValueFactory<>("reorderLevel"));
        colCost.setCellValueFactory(new PropertyValueFactory<>("costPrice"));
        colValue.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue()));
        colLevel.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue()));

        colCost.setCellFactory(col -> new TableCell<FurnitureDTO, Double>() {
            @Override
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : MONEY.format(v));
            }
        });

        colValue.setCellFactory(col -> new TableCell<FurnitureDTO, FurnitureDTO>() {
            @Override
            protected void updateItem(FurnitureDTO f, boolean empty) {
                super.updateItem(f, empty);
                setText(empty || f == null ? null : MONEY.format(f.getQuantity() * f.getCostPrice()));
            }
        });

        colLevel.setCellFactory(col -> new TableCell<FurnitureDTO, FurnitureDTO>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(FurnitureDTO f, boolean empty) {
                super.updateItem(f, empty);
                if (empty || f == null) {
                    setGraphic(null);
                    return;
                }
                String level = levelOf(f);
                badge.setText(level);
                badge.getStyleClass().setAll("status-badge", levelStyle(level));
                setGraphic(badge);
            }
        });

        inventoryTable.setFixedCellSize(44);
        inventoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        inventoryTable.setItems(stockList);
        inventoryTable.setPlaceholder(new Label("No inventory items found"));

        inventoryTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, item) -> {
                    if (item != null) {
                        showItem(item);
                    }
                });
    }

    private void setupHistoryTable() {
        colHDate.setCellValueFactory(d -> new ReadOnlyStringWrapper(
                d.getValue().getMovementDate() == null ? ""
                        : d.getValue().getMovementDate().format(DATE_FMT)));
        colHType.setCellValueFactory(d -> new ReadOnlyStringWrapper(
                typeLabel(d.getValue().getMovementType())));
        colHChange.setCellValueFactory(new PropertyValueFactory<>("quantityChange"));
        colHAfter.setCellValueFactory(new PropertyValueFactory<>("quantityAfter"));
        colHReason.setCellValueFactory(new PropertyValueFactory<>("reason"));

        colHChange.setCellFactory(col -> new TableCell<InventoryMovementDTO, Integer>() {
            @Override
            protected void updateItem(Integer v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) {
                    setText(null);
                    getStyleClass().removeAll("inv-in", "inv-out");
                    return;
                }
                setText(v > 0 ? "+" + v : String.valueOf(v));
                getStyleClass().removeAll("inv-in", "inv-out");
                if (v > 0) {
                    getStyleClass().add("inv-in");
                } else if (v < 0) {
                    getStyleClass().add("inv-out");
                }
            }
        });

        historyTable.setFixedCellSize(34);
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        historyTable.setItems(historyList);
        historyTable.setPlaceholder(new Label("No stock movements yet"));
    }

    // ================= COMBOS / LISTENERS =================

    private void setupCombos() {
        categoryIds.clear();
        try {
            for (Category c : categoryDAO.getAll()) {
                categoryIds.put(c.getName(), c.getCategoryId());
            }
        } catch (SQLException e) {
            showDbError(e);
        }

        List<String> cats = new ArrayList<>();
        cats.add(ALL_CATEGORIES);
        cats.addAll(categoryIds.keySet());
        filterCategoryComboBox.setItems(FXCollections.observableArrayList(cats));
        filterCategoryComboBox.getSelectionModel().selectFirst();

        filterLevelComboBox.setItems(FXCollections.observableArrayList(
                LEVEL_ALL, LEVEL_IN, LEVEL_LOW, LEVEL_OUT));
        filterLevelComboBox.getSelectionModel().selectFirst();

        adjustTypeComboBox.setItems(FXCollections.observableArrayList(ACTION_IN, ACTION_OUT, ACTION_SET));
        adjustTypeComboBox.getSelectionModel().selectFirst();
    }

    private void setupListeners() {
        searchField.textProperty().addListener((obs, o, n) -> loadTable());
        filterCategoryComboBox.valueProperty().addListener((obs, o, n) -> loadTable());
        filterLevelComboBox.valueProperty().addListener((obs, o, n) -> loadTable());

        adjustTypeComboBox.valueProperty().addListener((obs, o, n) ->
                qtyFieldLabel.setText(ACTION_SET.equals(n) ? "New Qty" : "Quantity"));
    }

    // ================= LOAD =================

    private void loadTable() {
        if (inventoryTable == null) {
            return;
        }
        try {
            String cat = filterCategoryComboBox.getValue();
            int categoryId = (cat == null || ALL_CATEGORIES.equals(cat)) ? 0 : categoryIds.getOrDefault(cat, 0);

            List<FurnitureDTO> all = furnitureDAO.search(searchField.getText(), categoryId);

            // cards are based on the category/search result, before the stock-level filter
            updateSummary(all);

            String level = filterLevelComboBox.getValue();
            List<FurnitureDTO> shown = new ArrayList<>();
            for (FurnitureDTO f : all) {
                if (level == null || LEVEL_ALL.equals(level) || level.equals(levelOf(f))) {
                    shown.add(f);
                }
            }

            int keepId = selected == null ? -1 : selected.getFurnitureId();
            stockList.setAll(shown);
            tableInfoLabel.setText("Showing " + shown.size() + " of " + all.size() + " entries");

            if (keepId > 0) {
                for (FurnitureDTO f : shown) {
                    if (f.getFurnitureId() == keepId) {
                        inventoryTable.getSelectionModel().select(f);
                        break;
                    }
                }
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    private void updateSummary(List<FurnitureDTO> items) {
        long units = 0;
        double value = 0;
        int low = 0;
        int out = 0;
        List<String> needReorder = new ArrayList<>();

        for (FurnitureDTO f : items) {
            units += f.getQuantity();
            value += f.getQuantity() * f.getCostPrice();
            String level = levelOf(f);
            if (LEVEL_LOW.equals(level)) {
                low++;
                needReorder.add(f.getName());
            } else if (LEVEL_OUT.equals(level)) {
                out++;
                needReorder.add(f.getName());
            }
        }

        totalItemsLabel.setText(String.valueOf(items.size()));
        totalUnitsLabel.setText(String.valueOf(units));
        stockValueLabel.setText(MONEY.format(value));
        lowStockLabel.setText(String.valueOf(low));
        outOfStockLabel.setText(String.valueOf(out));

        if (needReorder.isEmpty()) {
            alertLabel.setText("All items are above their reorder level");
        } else {
            alertLabel.setText(needReorder.size() + " item(s) need restocking");
        }
    }

    private void loadHistory(FurnitureDTO item) {
        try {
            historyList.setAll(inventoryDAO.getMovements(item.getFurnitureId(), 100));
        } catch (SQLException e) {
            historyList.clear();
            showDbError(e);
        }
    }

    // ================= FORM =================

    private void showItem(FurnitureDTO item) {
        selected = item;
        selectedItemLabel.setText(item.getCode() + " - " + item.getName()
                + "   |   On hand: " + item.getQuantity());
        reorderField.setText(String.valueOf(item.getReorderLevel()));
        adjustQtyField.clear();
        reasonField.clear();
        loadHistory(item);
    }

    private void clearForm() {
        selected = null;
        inventoryTable.getSelectionModel().clearSelection();
        selectedItemLabel.setText("Select an item from the table");
        adjustTypeComboBox.getSelectionModel().selectFirst();
        adjustQtyField.clear();
        reasonField.clear();
        reorderField.clear();
        historyList.clear();
    }

    // ================= ACTIONS =================

    @FXML
    void clickRefresh(ActionEvent event) {
        searchField.clear();
        filterCategoryComboBox.getSelectionModel().selectFirst();
        filterLevelComboBox.getSelectionModel().selectFirst();
        loadTable();
    }

    @FXML
    void clickClear(ActionEvent event) {
        clearForm();
    }

    @FXML
    void clickApply(ActionEvent event) {
        if (selected == null) {
            warn("Adjust Stock", "Please select an item from the table first.");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(adjustQtyField.getText().trim());
        } catch (NumberFormatException e) {
            warn("Adjust Stock", "Quantity must be a whole number.");
            return;
        }

        String action = adjustTypeComboBox.getValue();
        boolean isSet = ACTION_SET.equals(action);

        if (qty < 0 || (!isSet && qty == 0)) {
            warn("Adjust Stock", isSet ? "Quantity cannot be negative."
                                       : "Quantity must be greater than zero.");
            return;
        }

        String reason = reasonField.getText().trim();
        if (reason.isEmpty()) {
            warn("Adjust Stock", "Please enter a reason for this adjustment.");
            return;
        }

        String type = ACTION_IN.equals(action) ? InventoryDAO.STOCK_IN
                    : ACTION_OUT.equals(action) ? InventoryDAO.STOCK_OUT
                    : InventoryDAO.SET;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                action + ": " + qty + " unit(s) for \"" + selected.getName() + "\"?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Stock Adjustment");
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }

        try {
            int newQty = inventoryDAO.adjustStock(selected.getFurnitureId(), type, qty,
                    reason, SessionManager.getCurrentUserId());
            info("Adjust Stock", "Stock updated. New quantity on hand: " + newQty);
            loadTable();
            reselectCurrent();
        } catch (SQLException e) {
            warn("Adjust Stock", e.getMessage());
        }
    }

    @FXML
    void clickSaveReorder(ActionEvent event) {
        if (selected == null) {
            warn("Reorder Level", "Please select an item from the table first.");
            return;
        }
        int level;
        try {
            level = Integer.parseInt(reorderField.getText().trim());
        } catch (NumberFormatException e) {
            warn("Reorder Level", "Reorder level must be a whole number.");
            return;
        }
        if (level < 0) {
            warn("Reorder Level", "Reorder level cannot be negative.");
            return;
        }
        try {
            if (inventoryDAO.updateReorderLevel(selected.getFurnitureId(), level)) {
                info("Reorder Level", "Reorder level updated.");
                loadTable();
                reselectCurrent();
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    /** After a reload the DTO objects are new, so pick the same item again. */
    private void reselectCurrent() {
        if (selected == null) {
            return;
        }
        int id = selected.getFurnitureId();
        selected = null;
        for (FurnitureDTO f : stockList) {
            if (f.getFurnitureId() == id) {
                inventoryTable.getSelectionModel().clearSelection();
                inventoryTable.getSelectionModel().select(f);
                return;
            }
        }
        clearForm();
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }

    // ================= HELPERS =================

    private String levelOf(FurnitureDTO f) {
        if (f.getQuantity() <= 0) {
            return LEVEL_OUT;
        }
        if (f.getQuantity() <= f.getReorderLevel()) {
            return LEVEL_LOW;
        }
        return LEVEL_IN;
    }

    private String levelStyle(String level) {
        switch (level) {
            case LEVEL_OUT:
                return "status-out-of-stock";
            case LEVEL_LOW:
                return "status-low-stock";
            default:
                return "status-in-stock";
        }
    }

    private String typeLabel(String type) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case InventoryDAO.STOCK_IN:
                return "Stock In";
            case InventoryDAO.STOCK_OUT:
                return "Stock Out";
            case InventoryDAO.SET:
                return "Count";
            default:
                return type;
        }
    }

    private void showDbError(SQLException e) {
        e.printStackTrace();
        alert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
    }

    private void warn(String title, String msg) {
        alert(Alert.AlertType.WARNING, title, msg);
    }

    private void info(String title, String msg) {
        alert(Alert.AlertType.INFORMATION, title, msg);
    }

    private void alert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}
