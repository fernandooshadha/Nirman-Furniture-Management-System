package lk.ijse.nirman.controller;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;
import lk.ijse.nirman.dao.ExpensesDAO;
import lk.ijse.nirman.dao.OrderDAO;
import lk.ijse.nirman.dto.ExpenseDTO;
import lk.ijse.nirman.dto.OrderDTO;
import lk.ijse.nirman.dto.RefDTO;
import lk.ijse.nirman.model.ExpenseType;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SearchableCombo;
import lk.ijse.nirman.util.SessionManager;

public class ExpensesController {

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99"); // decimal(12,2)

    // ---------------- banner ----------------
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;

    // ---------------- form ----------------
    @FXML private TextField expenseIdField;
    @FXML private ComboBox<ExpenseType> typeCombo;
    @FXML private TextField amountField;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<RefDTO> orderCombo;
    @FXML private ComboBox<RefDTO> purchaseCombo;
    @FXML private TextArea descriptionArea;
    @FXML private Button saveBtn;
    @FXML private Button updateBtn;
    @FXML private Button deleteBtn;

    // ---------------- filters ----------------
    @FXML private TextField searchField;
    @FXML private ComboBox<ExpenseType> filterTypeCombo;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;

    // ---------------- table ----------------
    @FXML private TableView<ExpenseDTO> expenseTable;
    @FXML private TableColumn<ExpenseDTO, Integer> colId;
    @FXML private TableColumn<ExpenseDTO, LocalDate> colDate;
    @FXML private TableColumn<ExpenseDTO, String> colType;
    @FXML private TableColumn<ExpenseDTO, Double> colAmount;
    @FXML private TableColumn<ExpenseDTO, String> colOrder;
    @FXML private TableColumn<ExpenseDTO, String> colPurchase;
    @FXML private TableColumn<ExpenseDTO, String> colDescription;
    @FXML private TableColumn<ExpenseDTO, String> colRecordedBy;
    @FXML private Label countLabel;
    @FXML private Label totalLabel;

    private final ExpensesDAO expensesDAO = new ExpensesDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final ObservableList<ExpenseDTO> expenseList = FXCollections.observableArrayList();

    /** Placeholder entry for the "all types" filter (type id 0 = no filter). */
    private final ExpenseType allTypes = new ExpenseType(0, "All Types");

    private SearchableCombo.Handle<RefDTO> orderPicker;
    private SearchableCombo.Handle<RefDTO> purchasePicker;
    private ExpenseDTO selected;

    @FXML
    public void initialize() {
        showLoggedInUser();
        setupTable();
        setupCombos();
        loadTypes();
        loadLinkOptions();
        datePicker.setValue(LocalDate.now());
        updateButtons();
        loadExpenses();
    }

    // ---------------- setup ----------------

    private void showLoggedInUser() {
        String username = SessionManager.getCurrentUsername();
        usernameLabel.setText(username == null ? "Guest" : username);
        roleLabel.setText(lk.ijse.nirman.util.UserRole.currentDisplayName());
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("expenseId"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("expenseDate"));
        colType.setCellValueFactory(new PropertyValueFactory<>("typeName"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colOrder.setCellValueFactory(new PropertyValueFactory<>("orderLabel"));
        colPurchase.setCellValueFactory(new PropertyValueFactory<>("purchaseLabel"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colRecordedBy.setCellValueFactory(new PropertyValueFactory<>("recordedBy"));

        colAmount.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : MONEY.format(value));
                setStyle("-fx-alignment: CENTER-RIGHT;");
            }
        });

        expenseTable.setItems(expenseList);
        expenseTable.setPlaceholder(new Label("No expenses found."));
        expenseTable.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (row != null) {
                fillForm(row);
            }
        });
    }

    private void setupCombos() {
        StringConverter<ExpenseType> typeText = new StringConverter<>() {
            @Override
            public String toString(ExpenseType t) {
                return t == null ? "" : t.getTypeName();
            }

            @Override
            public ExpenseType fromString(String s) {
                return null; // these two combos are not editable
            }
        };
        typeCombo.setConverter(typeText);
        filterTypeCombo.setConverter(typeText);

        orderPicker = SearchableCombo.install(orderCombo, RefDTO::getLabel);
        purchasePicker = SearchableCombo.install(purchaseCombo, RefDTO::getLabel);

        // filters apply as soon as they change
        filterTypeCombo.valueProperty().addListener((o, a, b) -> loadExpenses());
        fromDatePicker.valueProperty().addListener((o, a, b) -> loadExpenses());
        toDatePicker.valueProperty().addListener((o, a, b) -> loadExpenses());
    }

    private void loadTypes() {
        try {
            expensesDAO.ensureDefaultTypes();
            List<ExpenseType> types = expensesDAO.getTypes();

            Integer keepForm = typeCombo.getValue() == null ? null : typeCombo.getValue().getTypeId();
            Integer keepFilter = filterTypeCombo.getValue() == null ? 0 : filterTypeCombo.getValue().getTypeId();

            typeCombo.setItems(FXCollections.observableArrayList(types));
            ObservableList<ExpenseType> filterItems = FXCollections.observableArrayList(allTypes);
            filterItems.addAll(types);
            filterTypeCombo.setItems(filterItems);

            typeCombo.setValue(findType(types, keepForm));
            ExpenseType restored = keepFilter == 0 ? allTypes : findType(types, keepFilter);
            filterTypeCombo.setValue(restored == null ? allTypes : restored);
        } catch (SQLException e) {
            handleDbError(e);
        }
    }

    private ExpenseType findType(List<ExpenseType> types, Integer id) {
        if (id == null) {
            return null;
        }
        for (ExpenseType t : types) {
            if (t.getTypeId() == id) {
                return t;
            }
        }
        return null;
    }

    /** Orders and purchases an expense can optionally be linked to. */
    private void loadLinkOptions() {
        try {
            List<RefDTO> orders = new java.util.ArrayList<>();
            for (OrderDTO o : orderDAO.getRecentOrders(300)) {
                orders.add(new RefDTO(o.getOrderId(), o.getOrderCode()
                        + " - " + (o.getCustomerName() == null ? "-" : o.getCustomerName())
                        + " - Rs. " + MONEY.format(o.getTotalAmount() == null ? BigDecimal.ZERO : o.getTotalAmount())));
            }
            orderPicker.setItems(orders);
            purchasePicker.setItems(expensesDAO.getPurchaseRefs(300));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Could not load orders/purchases: " + e.getMessage());
        }
    }

    // ---------------- CRUD ----------------

    @FXML
    void handleSave(ActionEvent event) {
        ExpenseDTO e = readForm();
        if (e == null) {
            return;
        }
        try {
            int userId = SessionManager.getCurrentUserId();
            int newId = expensesDAO.save(e, userId > 0 ? userId : null);
            if (newId > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Saved", "Expense " + newId + " saved.");
                clearForm();
                loadExpenses();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "The expense could not be saved.");
            }
        } catch (SQLException ex) {
            handleDbError(ex);
        }
    }

    @FXML
    void handleUpdate(ActionEvent event) {
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select an expense from the table first.");
            return;
        }
        ExpenseDTO e = readForm();
        if (e == null) {
            return;
        }
        e.setExpenseId(selected.getExpenseId());
        try {
            if (expensesDAO.update(e)) {
                showAlert(Alert.AlertType.INFORMATION, "Updated", "Expense updated successfully.");
                clearForm();
                loadExpenses();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "The expense could not be updated.");
            }
        } catch (SQLException ex) {
            handleDbError(ex);
        }
    }

    @FXML
    void handleDelete(ActionEvent event) {
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select an expense from the table first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Expense");
        confirm.setHeaderText(null);
        confirm.setContentText("Delete expense " + selected.getExpenseId() + " (" + selected.getTypeName()
                + ", Rs. " + MONEY.format(selected.getAmount()) + ")? This cannot be undone.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }
        try {
            if (expensesDAO.delete(selected.getExpenseId())) {
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Expense deleted successfully.");
                clearForm();
                loadExpenses();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "The expense could not be deleted.");
            }
        } catch (SQLException ex) {
            handleDbError(ex);
        }
    }

    @FXML
    void handleClear(ActionEvent event) {
        clearForm();
    }

    @FXML
    void handleAddType(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("New Expense Type");
        dialog.setHeaderText(null);
        dialog.setContentText("Type name:");
        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;
        }
        String name = result.get().trim();
        if (name.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Type name cannot be empty.");
            return;
        }
        if (name.length() > 80) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Type name must be 80 characters or fewer.");
            return;
        }
        try {
            if (expensesDAO.typeExists(name)) {
                showAlert(Alert.AlertType.WARNING, "Duplicate", "An expense type named \"" + name + "\" already exists.");
                return;
            }
            int id = expensesDAO.addType(name);
            if (id <= 0) {
                showAlert(Alert.AlertType.ERROR, "Error", "The type could not be saved.");
                return;
            }
            loadTypes();
            typeCombo.setValue(findType(typeCombo.getItems(), id)); // select the new one
        } catch (SQLException ex) {
            handleDbError(ex);
        }
    }

    // ---------------- search / export ----------------

    @FXML
    void handleSearch(ActionEvent event) {
        loadExpenses();
    }

    @FXML
    void handleResetFilters(ActionEvent event) {
        searchField.clear();
        filterTypeCombo.setValue(allTypes);
        fromDatePicker.setValue(null);
        toDatePicker.setValue(null);
        loadExpenses();
    }

    @FXML
    void handleExport(ActionEvent event) {
        if (expenseList.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Nothing to Export", "There are no expenses in the list.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Expenses");
        chooser.setInitialFileName("expenses-" + LocalDate.now() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV file (*.csv)", "*.csv"));
        File file = chooser.showSaveDialog(expenseTable.getScene().getWindow());
        if (file == null) {
            return;
        }
        try (BufferedWriter out = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            out.write('\uFEFF'); // byte-order mark so Excel reads UTF-8 correctly
            out.write("Expense ID,Date,Type,Amount,Order,Purchase,Description,Recorded By");
            out.newLine();
            for (ExpenseDTO e : expenseList) {
                out.write(String.join(",",
                        String.valueOf(e.getExpenseId()),
                        String.valueOf(e.getExpenseDate()),
                        csv(e.getTypeName()),
                        String.format("%.2f", e.getAmount()),
                        csv(e.getOrderLabel()),
                        csv(e.getPurchaseLabel()),
                        csv(e.getDescription()),
                        csv(e.getRecordedBy())));
                out.newLine();
            }
            showAlert(Alert.AlertType.INFORMATION, "Exported", expenseList.size() + " expenses saved to\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            ex.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Export Failed", ex.getMessage());
        }
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }

    // ---------------- helpers ----------------

    private void loadExpenses() {
        try {
            ExpenseType type = filterTypeCombo.getValue();
            Integer typeId = type == null || type.getTypeId() == 0 ? null : type.getTypeId();
            LocalDate from = fromDatePicker.getValue();
            LocalDate to = toDatePicker.getValue();
            if (from != null && to != null && from.isAfter(to)) {
                showAlert(Alert.AlertType.WARNING, "Validation", "The \"From\" date is after the \"To\" date.");
                return;
            }
            expenseList.setAll(expensesDAO.search(searchField.getText(), typeId, from, to));
            updateSummary();
        } catch (SQLException e) {
            handleDbError(e);
        }
    }

    private void updateSummary() {
        double total = 0;
        for (ExpenseDTO e : expenseList) {
            total += e.getAmount();
        }
        countLabel.setText("Records: " + expenseList.size());
        totalLabel.setText("Total: Rs. " + MONEY.format(total));
    }

    private void fillForm(ExpenseDTO e) {
        {
            selected = e;
            expenseIdField.setText(String.valueOf(e.getExpenseId()));
            typeCombo.setValue(findType(typeCombo.getItems(), e.getTypeId()));
            amountField.setText(String.format("%.2f", e.getAmount()));
            datePicker.setValue(e.getExpenseDate());
            descriptionArea.setText(e.getDescription() == null ? "" : e.getDescription());

            orderPicker.clear();
            if (e.getOrderId() != null) {
                int id = e.getOrderId();
                RefDTO ref = orderPicker.find(r -> r.getId() == id);
                orderPicker.select(ref != null ? ref : new RefDTO(id, e.getOrderLabel()));
            }
            purchasePicker.clear();
            if (e.getPurchaseId() != null) {
                int id = e.getPurchaseId();
                RefDTO ref = purchasePicker.find(r -> r.getId() == id);
                purchasePicker.select(ref != null ? ref : new RefDTO(id, e.getPurchaseLabel()));
            }
            updateButtons();
        }
    }

    private void clearForm() {
        selected = null;
        expenseTable.getSelectionModel().clearSelection();
        expenseIdField.clear();
        typeCombo.setValue(null);
        amountField.clear();
        datePicker.setValue(LocalDate.now());
        orderPicker.clear();
        purchasePicker.clear();
        descriptionArea.clear();
        updateButtons();
    }

    private void updateButtons() {
        saveBtn.setDisable(selected != null);
        updateBtn.setDisable(selected == null);
        deleteBtn.setDisable(selected == null);
    }

    /** Validates the form; returns null (after showing a message) when something is wrong. */
    private ExpenseDTO readForm() {
        ExpenseType type = typeCombo.getValue();
        if (type == null) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Please select an expense type.");
            typeCombo.requestFocus();
            return null;
        }

        String amountText = amountField.getText() == null ? "" : amountField.getText().trim().replace(",", "");
        if (amountText.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Please enter the amount.");
            amountField.requestFocus();
            return null;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            showAlert(Alert.AlertType.WARNING, "Validation", "The amount must be a number, for example 2500.00.");
            amountField.requestFocus();
            return null;
        }
        if (amount.signum() <= 0) {
            showAlert(Alert.AlertType.WARNING, "Validation", "The amount must be greater than zero.");
            amountField.requestFocus();
            return null;
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            showAlert(Alert.AlertType.WARNING, "Validation", "The amount is too large.");
            amountField.requestFocus();
            return null;
        }

        LocalDate date = datePicker.getValue();
        if (date == null) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Please choose the expense date.");
            datePicker.requestFocus();
            return null;
        }
        if (date.isAfter(LocalDate.now())) {
            showAlert(Alert.AlertType.WARNING, "Validation", "The expense date cannot be in the future.");
            datePicker.requestFocus();
            return null;
        }

        // an order / purchase is optional, but text that matches nothing is a mistake
        RefDTO order = orderPicker.getSelected();
        if (order == null && !isBlank(orderCombo.getEditor().getText())) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Pick the related order from the list, or leave it empty.");
            orderCombo.requestFocus();
            return null;
        }
        RefDTO purchase = purchasePicker.getSelected();
        if (purchase == null && !isBlank(purchaseCombo.getEditor().getText())) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Pick the related purchase from the list, or leave it empty.");
            purchaseCombo.requestFocus();
            return null;
        }

        String description = descriptionArea.getText() == null ? "" : descriptionArea.getText().trim();
        if (description.length() > 1000) {
            showAlert(Alert.AlertType.WARNING, "Validation", "The description must be 1000 characters or fewer.");
            descriptionArea.requestFocus();
            return null;
        }

        ExpenseDTO e = new ExpenseDTO();
        e.setTypeId(type.getTypeId());
        e.setTypeName(type.getTypeName());
        e.setAmount(amount.doubleValue());
        e.setExpenseDate(date);
        e.setOrderId(order == null ? null : order.getId());
        e.setPurchaseId(purchase == null ? null : purchase.getId());
        e.setDescription(description);
        return e;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String csv(String value) {
        if (value == null) {
            return "";
        }
        String v = value.replace("\"", "\"\"");
        return v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r") ? "\"" + v + "\"" : v;
    }

    private void handleDbError(SQLException e) {
        e.printStackTrace();
        showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
