package lk.ijse.nirman.controller;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import lk.ijse.nirman.dao.SupplierDAO;
import lk.ijse.nirman.model.Supplier;
import lk.ijse.nirman.util.SessionManager;

public class SupplierController {

    // ---------------- FXML fields ----------------

    @FXML private HBox bottomSection;
    @FXML private Button categoryBtn;
    @FXML private Button clearBtn;

    @FXML private TableColumn<Supplier, String> colAddress;
    @FXML private TableColumn<Supplier, String> colEmail;
    @FXML private TableColumn<Supplier, String> colName;
    @FXML private TableColumn<Supplier, String> colPhone;
    @FXML private TableColumn<Supplier, Integer> colSupplierId;

    @FXML private Button customerBtn;
    @FXML private VBox customerForm;
    @FXML private TableView<Supplier> customerTable;
    @FXML private VBox customerTableSection;
    @FXML private Button deleteBtn;
    @FXML private Button deliveryBtn;
    @FXML private Label descriptionLabel;
    @FXML private Button expensesBtn;
    @FXML private Button exportExcelBtn;
    @FXML private Button exportPdfBtn;
    @FXML private HBox headerBox;
    @FXML private Button homeMenu;
    @FXML private ImageView logoImage;
    @FXML private Button logoutBtn;
    @FXML private VBox mainContent;
    @FXML private BorderPane mainPane;
    @FXML private Button orderBtn;
    @FXML private Button paymentBtn;
    @FXML private Button printBtn;
    @FXML private Button profileBtn;
    @FXML private Button purchaseBtn;
    @FXML private Button refreshBtn;
    @FXML private Button reportBtn;
    @FXML private Label roleLabel;
    @FXML private Button saveBtn;
    @FXML private Button searchBtn;
    @FXML private TextField searchField;
    @FXML private VBox searchPanel;
    @FXML private Button settingsBtn;
    @FXML private AnchorPane sidebarPane;
    @FXML private TextArea supplierAddressField;
    @FXML private Button supplierBtn;
    @FXML private TextField supplierEmailField;
    @FXML private TextField supplierIdField;
    @FXML private TextField supplierNameField;
    @FXML private TextField supplierPhoneField;
    @FXML private VBox tableActions;
    @FXML private Button topLogoutBtn;
    @FXML private HBox topSection;
    @FXML private Button updateBtn;
    @FXML private HBox userProfileBox;
    @FXML private Label usernameLabel;
    @FXML private Label welcomeLabel;


    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final ObservableList<Supplier> supplierList = FXCollections.observableArrayList();

    private Supplier selectedSupplier;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[0-9]{9,15}$");

    @FXML
    public void initialize() {
        colSupplierId.setCellValueFactory(new PropertyValueFactory<>("supplierId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        customerTable.setItems(supplierList);

        loadAllSuppliers();
    }

    // ---------------- CRUD handlers ----------------

    @FXML
    void handleSaveSupplier(ActionEvent event) {
        if (!validateForm(0)) {
            return;
        }
        try {
            Supplier s = readForm();
            int newId = supplierDAO.save(s);
            if (newId > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Saved", "Supplier saved with ID " + newId + ".");
                clearForm();
                loadAllSuppliers();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Supplier could not be saved.");
            }
        } catch (SQLException e) {
            handleDbError(e);
        }
    }

    @FXML
    void handleUpdateSupplier(ActionEvent event) {
        if (selectedSupplier == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a supplier from the table first.");
            return;
        }
        if (!validateForm(selectedSupplier.getSupplierId())) {
            return;
        }
        try {
            Supplier s = readForm();
            s.setSupplierId(selectedSupplier.getSupplierId());
            s.setContactPerson(selectedSupplier.getContactPerson()); // not on the form, keep as is

            if (supplierDAO.update(s)) {
                showAlert(Alert.AlertType.INFORMATION, "Updated", "Supplier updated successfully.");
                clearForm();
                loadAllSuppliers();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Supplier could not be updated.");
            }
        } catch (SQLException e) {
            handleDbError(e);
        }
    }

    @FXML
    void handleDeleteSupplier(ActionEvent event) {
        if (selectedSupplier == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a supplier from the table first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Supplier");
        confirm.setHeaderText(null);
        confirm.setContentText("Delete supplier \"" + selectedSupplier.getName() + "\"?");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }
        try {
            if (supplierDAO.delete(selectedSupplier.getSupplierId())) {
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Supplier deleted successfully.");
                clearForm();
                loadAllSuppliers();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Supplier could not be deleted.");
            }
        } catch (SQLException e) {
            handleDbError(e);
        }
    }

    @FXML
    void handleClearFields(ActionEvent event) {
        clearForm();
        customerTable.getSelectionModel().clearSelection();
    }

    @FXML
    void handleSearchSupplier(ActionEvent event) {
        String keyword = searchField.getText() == null ? "" : searchField.getText().trim();
        if (keyword.isEmpty()) {
            loadAllSuppliers();
            return;
        }
        try {
            List<Supplier> results = supplierDAO.search(keyword);
            supplierList.setAll(results);
            if (results.isEmpty()) {
                showAlert(Alert.AlertType.INFORMATION, "No Results", "No suppliers match \"" + keyword + "\".");
            }
        } catch (SQLException e) {
            handleDbError(e);
        }
    }

    @FXML
    void handleRefreshSupplier(ActionEvent event) {
        searchField.clear();
        clearForm();
        customerTable.getSelectionModel().clearSelection();
        loadAllSuppliers();
    }

    @FXML
    void handleTableClick(MouseEvent event) {
        Supplier s = customerTable.getSelectionModel().getSelectedItem();
        if (s == null) {
            return;
        }
        selectedSupplier = s;
        supplierIdField.setText(String.valueOf(s.getSupplierId()));
        supplierNameField.setText(s.getName());
        supplierAddressField.setText(s.getAddress() == null ? "" : s.getAddress());
        supplierPhoneField.setText(s.getPhone() == null ? "" : s.getPhone());
        supplierEmailField.setText(s.getEmail() == null ? "" : s.getEmail());
    }

    @FXML
    void handlePrintSupplier(ActionEvent event) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            showAlert(Alert.AlertType.ERROR, "Print Error", "No printer is available.");
            return;
        }
        if (job.showPrintDialog(customerTable.getScene().getWindow())) {
            if (job.printPage(customerTable)) {
                job.endJob();
            } else {
                showAlert(Alert.AlertType.ERROR, "Print Error", "Printing failed.");
            }
        }
    }

    @FXML
    void handleExportPDFSupplier(ActionEvent event) {
        showAlert(Alert.AlertType.INFORMATION, "Coming Soon", "Export to PDF is not implemented yet.");
    }

    @FXML
    void handleExportExcelSupplier(ActionEvent event) {
        showAlert(Alert.AlertType.INFORMATION, "Coming Soon", "Export to Excel is not implemented yet.");
    }

    @FXML
    void clickSupplierLogOutBtn(ActionEvent event) {
        SessionManager.logout();
        navigate(event, "/lk/ijse/nirman/view/MainMenu.fxml");
    }

    @FXML
    void handleCategory(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Category.fxml");
    }

    @FXML
    void handleCustomer(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Customer.fxml");
    }

    @FXML
    void handleDashboard(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Dashboard.fxml");
    }

    @FXML
    void handleDelivery(ActionEvent event) {

    }

    @FXML
    void handleExpenses(ActionEvent event) {

    }

    @FXML
    void handleOrder(ActionEvent event) {

    }

    @FXML
    void handlePayment(ActionEvent event) {

    }

    @FXML
    void handleProfile(ActionEvent event) {

    }

    @FXML
    void handlePurchase(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Purchase.fxml");
    }

    @FXML
    void handleReport(ActionEvent event) {

    }

    @FXML
    void handleSettings(ActionEvent event) {

    }

    private void loadAllSuppliers() {
        try {
            supplierList.setAll(supplierDAO.getAll());
        } catch (SQLException e) {
            handleDbError(e);
        }
    }

    private Supplier readForm() {
        Supplier s = new Supplier();
        s.setName(supplierNameField.getText().trim());
        s.setAddress(supplierAddressField.getText().trim());
        s.setPhone(cleanPhone(supplierPhoneField.getText()));
        s.setEmail(supplierEmailField.getText().trim());
        return s;
    }

    private void clearForm() {
        selectedSupplier = null;
        supplierIdField.clear();
        supplierNameField.clear();
        supplierAddressField.clear();
        supplierPhoneField.clear();
        supplierEmailField.clear();
    }

    private String cleanPhone(String raw) {
        return raw == null ? "" : raw.replaceAll("[\\s-]", "");
    }

    private boolean validateForm(int excludeId) {
        String name = supplierNameField.getText() == null ? "" : supplierNameField.getText().trim();
        String phone = cleanPhone(supplierPhoneField.getText());
        String email = supplierEmailField.getText() == null ? "" : supplierEmailField.getText().trim();

        if (name.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Supplier name is required.");
            supplierNameField.requestFocus();
            return false;
        }
        if (name.length() > 120) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Supplier name must be 120 characters or fewer.");
            supplierNameField.requestFocus();
            return false;
        }
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Enter a valid phone number (9 to 15 digits).");
            supplierPhoneField.requestFocus();
            return false;
        }
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Enter a valid email address.");
            supplierEmailField.requestFocus();
            return false;
        }
        try {
            if (!phone.isEmpty() && supplierDAO.phoneExists(phone, excludeId)) {
                showAlert(Alert.AlertType.WARNING, "Duplicate", "Another supplier already uses this phone number.");
                supplierPhoneField.requestFocus();
                return false;
            }
            if (!email.isEmpty() && supplierDAO.emailExists(email, excludeId)) {
                showAlert(Alert.AlertType.WARNING, "Duplicate", "Another supplier already uses this email.");
                supplierEmailField.requestFocus();
                return false;
            }
        } catch (SQLException e) {
            handleDbError(e);
            return false;
        }
        return true;
    }

    private void handleDbError(SQLException e) {
        e.printStackTrace();
        showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
    }

    private void navigate(ActionEvent event, String fxmlPath) {
        try {
            URL resource = getClass().getResource(fxmlPath);
            if (resource == null) {
                throw new IOException("FXML file not found: " + fxmlPath);
            }
            Parent root = FXMLLoader.load(resource);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Navigation Error", e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    void handleFurnitureCustomer(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Furniture.fxml");
    }

    @FXML
    void handleInventoryCustomer(ActionEvent event) {

    }

}