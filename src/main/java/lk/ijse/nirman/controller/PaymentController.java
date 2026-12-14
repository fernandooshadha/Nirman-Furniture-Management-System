package lk.ijse.nirman.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import lk.ijse.nirman.dao.OrderDAO;
import lk.ijse.nirman.dto.OrderDTO;
import lk.ijse.nirman.dto.PaymentDTO;
import lk.ijse.nirman.model.PaymentMethod;
import lk.ijse.nirman.services.PaymentService;
import lk.ijse.nirman.services.custom.impl.PaymentServiceImpl;
import lk.ijse.nirman.tm.PaymentHistoryTM;
import lk.ijse.nirman.tm.PaymentItemTM;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SearchableCombo;
import lk.ijse.nirman.util.SessionManager;

public class PaymentController {

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter REF_STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PaymentService paymentService = new PaymentServiceImpl();
    private final ObservableList<PaymentItemTM> items = FXCollections.observableArrayList();
    private final ObservableList<PaymentHistoryTM> history = FXCollections.observableArrayList();
    private final Map<Integer, String> methodNames = new HashMap<>();

    private final OrderDAO orderDAO = new OrderDAO();
    private SearchableCombo.Handle<OrderDTO> orderPicker;
    private boolean loadingOrder = false;

    private OrderDTO currentOrder;
    private BigDecimal currentBalance = BigDecimal.ZERO;

    // header
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;

    // order details
    @FXML private ComboBox<OrderDTO> orderIdField;
    @FXML private TextField customerField;
    @FXML private TextField orderDateField;
    @FXML private TextField statusField;
    @FXML private Button loadBtn;

    @FXML private TableView<PaymentItemTM> itemTable;
    @FXML private TableColumn<PaymentItemTM, Integer> colNo;
    @FXML private TableColumn<PaymentItemTM, String> colItem;
    @FXML private TableColumn<PaymentItemTM, Integer> colQty;
    @FXML private TableColumn<PaymentItemTM, BigDecimal> colUnitPrice;
    @FXML private TableColumn<PaymentItemTM, BigDecimal> colLineTotal;

    @FXML private Label totalLabel;
    @FXML private Label paidLabel;
    @FXML private Label balanceLabel;

    // payment form
    @FXML private ComboBox<PaymentMethod> methodCombo;
    @FXML private TextField amountField;
    @FXML private TextField paymentDateField;
    @FXML private TextField referenceField;
    @FXML private Button recordBtn;

    @FXML private TableView<PaymentHistoryTM> historyTable;
    @FXML private TableColumn<PaymentHistoryTM, String> colHDate;
    @FXML private TableColumn<PaymentHistoryTM, String> colHMethod;
    @FXML private TableColumn<PaymentHistoryTM, BigDecimal> colHAmount;
    @FXML private TableColumn<PaymentHistoryTM, String> colHRef;

    // ---------------------------------------------------------------- setup

    @FXML
    public void initialize() {
        String username = SessionManager.getCurrentUsername();
        usernameLabel.setText(username == null ? "Guest" : username);
        roleLabel.setText(lk.ijse.nirman.util.UserRole.currentDisplayName());

        colNo.setCellValueFactory(new PropertyValueFactory<>("no"));
        colItem.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colUnitPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        colLineTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colUnitPrice.setCellFactory(c -> moneyCell());
        colLineTotal.setCellFactory(c -> moneyCell());
        itemTable.setItems(items);

        colHDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colHMethod.setCellValueFactory(new PropertyValueFactory<>("method"));
        colHAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colHRef.setCellValueFactory(new PropertyValueFactory<>("reference"));
        colHAmount.setCellFactory(c -> moneyCell());
        historyTable.setItems(history);

        methodCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(PaymentMethod m) {
                return m == null ? "" : m.getMethodName();
            }

            @Override
            public PaymentMethod fromString(String s) {
                return null;
            }
        });

        orderDateField.setEditable(false);
        customerField.setEditable(false);
        statusField.setEditable(false);

        orderPicker = SearchableCombo.install(orderIdField, o ->
                o.getOrderCode()
                        + " - " + (o.getCustomerName() == null ? "-" : o.getCustomerName())
                        + " - Rs. " + MONEY.format(o.getTotalAmount() == null ? BigDecimal.ZERO : o.getTotalAmount())
                        + " - " + o.getStatus());

        loadMethods();
        loadOrderOptions();
        clearAll();
    }

    /** Fills the order dropdown so the user can pick an order instead of remembering its number. */
    private void loadOrderOptions() {
        loadingOrder = true; // changing the list fires the combo's action - ignore it
        try {
            orderPicker.setItems(orderDAO.getRecentOrders(300));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Could not load orders: " + e.getMessage());
        } finally {
            loadingOrder = false;
        }
    }

    private <T> TableCell<T, BigDecimal> moneyCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : MONEY.format(value));
            }
        };
    }

    private void loadMethods() {
        try {
            List<PaymentMethod> methods = paymentService.getPaymentMethods();
            methodNames.clear();
            for (PaymentMethod m : methods) {
                methodNames.put(m.getMethodId(), m.getMethodName());
            }
            methodCombo.setItems(FXCollections.observableArrayList(methods));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Could not load payment methods: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- actions

    @FXML
    void handleLoadOrder(ActionEvent event) {
        if (loadingOrder || orderPicker.isBusy()) {
            return; // the dropdown is filtering / reloading itself - not a user choice
        }
        // picked from the dropdown, or typed by hand (5 / ORD-00005) as a fallback
        OrderDTO picked = orderPicker.getSelected();
        String key = picked != null
                ? String.valueOf(picked.getOrderId())
                : orderIdField.getEditor().getText().trim();
        if (key.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing Data", "Select an order from the list.");
            return;
        }
        loadingOrder = true;
        try {
            OrderDTO order = paymentService.findOrder(key);
            if (order == null) {
                showAlert(Alert.AlertType.WARNING, "Not Found", "No order found for " + key + ".");
                return;
            }
            currentOrder = order;
            customerField.setText(order.getCustomerName() == null ? "" : order.getCustomerName());
            orderDateField.setText(order.getOrderDate() == null ? "" : order.getOrderDate().format(DATE_TIME));
            statusField.setText(order.getStatus());

            items.setAll(paymentService.getOrderItems(order.getOrderId()));
            refreshPayments();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        } finally {
            loadingOrder = false;
        }
    }

    @FXML
    void handleRecordPayment(ActionEvent event) {
        if (currentOrder == null) {
            showAlert(Alert.AlertType.WARNING, "No Order", "Load an order first.");
            return;
        }
        PaymentMethod method = methodCombo.getValue();
        if (method == null) {
            showAlert(Alert.AlertType.WARNING, "Missing Data", "Select a payment method.");
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountField.getText().trim().replace(",", ""));
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Invalid Amount", "Enter the amount as a number, for example 25000 or 25000.50.");
            return;
        }
        if (amount.signum() <= 0) {
            showAlert(Alert.AlertType.WARNING, "Invalid Amount", "Amount must be greater than zero.");
            return;
        }
        if (amount.compareTo(currentBalance) > 0) {
            showAlert(Alert.AlertType.WARNING, "Invalid Amount",
                    "Amount is more than the remaining balance (Rs. " + MONEY.format(currentBalance) + ").");
            return;
        }

        LocalDate date;
        try {
            date = LocalDate.parse(paymentDateField.getText().trim());
        } catch (DateTimeParseException e) {
            showAlert(Alert.AlertType.WARNING, "Invalid Date", "Use the format yyyy-MM-dd.");
            return;
        }

        String reference = referenceField.getText().trim();
        if (reference.isEmpty()) {
            reference = method.getMethodName().toUpperCase().replace(' ', '-') + "-"
                    + java.time.LocalDateTime.now().format(REF_STAMP);
        }

        PaymentDTO dto = new PaymentDTO();
        dto.setOrderId(currentOrder.getOrderId());
        dto.setMethodId(method.getMethodId());
        dto.setAmount(amount);
        dto.setPaidDate(date.atTime(LocalTime.now()));
        dto.setReferenceNo(reference);
        dto.setReceivedBy(SessionManager.getUserId());

        try {
            if (paymentService.recordPayment(dto)) {
                showAlert(Alert.AlertType.INFORMATION, "Saved",
                        "Payment of Rs. " + MONEY.format(amount) + " recorded for " + currentOrder.getOrderCode() + ".");
                // reload the order so the status shows COMPLETED once it is fully paid
                OrderDTO fresh = paymentService.findOrder(String.valueOf(currentOrder.getOrderId()));
                if (fresh != null) {
                    currentOrder = fresh;
                    statusField.setText(fresh.getStatus());
                }
                refreshPayments();
            } else {
                showAlert(Alert.AlertType.ERROR, "Save Failed", "The payment could not be saved.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            showAlert(Alert.AlertType.WARNING, "Cannot Record Payment", e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    @FXML
    void handleClear(ActionEvent event) {
        clearAll();
    }

    @FXML
    void handleBack(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Order.fxml", "Order");
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }

    // ---------------------------------------------------------------- helpers

    /** Reloads the payment history, the paid / balance figures and the amount box. */
    private void refreshPayments() throws Exception {
        history.clear();
        for (PaymentDTO p : paymentService.getPayments(currentOrder.getOrderId())) {
            history.add(new PaymentHistoryTM(
                    p.getPaidDate() == null ? "" : p.getPaidDate().format(DATE_TIME),
                    methodNames.getOrDefault(p.getMethodId(), "Method " + p.getMethodId()),
                    p.getAmount(),
                    p.getReferenceNo() == null ? "" : p.getReferenceNo()));
        }

        BigDecimal total = currentOrder.getTotalAmount();
        BigDecimal paid = paymentService.getTotalPaid(currentOrder.getOrderId());
        currentBalance = total.subtract(paid).max(BigDecimal.ZERO);

        totalLabel.setText("Rs. " + MONEY.format(total));
        paidLabel.setText("Rs. " + MONEY.format(paid));
        balanceLabel.setText("Rs. " + MONEY.format(currentBalance));

        boolean cancelled = "CANCELLED".equalsIgnoreCase(currentOrder.getStatus());
        boolean settled = currentBalance.signum() == 0;
        recordBtn.setDisable(cancelled || settled);
        amountField.setText(settled || cancelled ? "" : currentBalance.setScale(2, RoundingMode.HALF_UP).toPlainString());
        paymentDateField.setText(LocalDate.now().toString());
    }

    private void clearAll() {
        currentOrder = null;
        currentBalance = BigDecimal.ZERO;
        loadingOrder = true;
        try {
            orderPicker.clear();
        } finally {
            loadingOrder = false;
        }
        customerField.clear();
        orderDateField.clear();
        statusField.clear();
        items.clear();
        history.clear();
        totalLabel.setText("Rs. 0.00");
        paidLabel.setText("Rs. 0.00");
        balanceLabel.setText("Rs. 0.00");
        methodCombo.getSelectionModel().clearSelection();
        amountField.clear();
        referenceField.clear();
        paymentDateField.setText(LocalDate.now().toString());
        recordBtn.setDisable(false);
        orderIdField.requestFocus();
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
