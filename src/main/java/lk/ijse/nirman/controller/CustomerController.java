package lk.ijse.nirman.controller;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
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
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import lk.ijse.nirman.dao.CustomerDAO;
import lk.ijse.nirman.model.Customer;
import lk.ijse.nirman.util.SessionManager;
import lk.ijse.nirman.util.ValidationUtil;

import java.net.URL;
import java.util.ResourceBundle;

public class CustomerController implements Initializable {

    // ---------- Form ----------
    @FXML
    private TextField customerIdField;

    @FXML
    private TextField nameField;

    @FXML
    private TextArea addressField;

    @FXML
    private TextField phoneField;

    @FXML
    private TextField emailField;

    @FXML
    private Button saveBtn;

    @FXML
    private Button updateBtn;

    @FXML
    private Button deleteBtn;

    @FXML
    private Button clearBtn;

    // ---------- Table ----------
    @FXML
    private TableView<Customer> customerTable;

    @FXML
    private TableColumn<Customer, Integer> colCustomerId;

    @FXML
    private TableColumn<Customer, String> colName;

    @FXML
    private TableColumn<Customer, String> colAddress;

    @FXML
    private TableColumn<Customer, String> colPhone;

    @FXML
    private TableColumn<Customer, String> colEmail;

    // ---------- Search / table actions ----------
    @FXML
    private TextField searchField;

    @FXML
    private Button searchBtn;

    @FXML
    private Button refreshBtn;

    @FXML
    private Button printBtn;

    @FXML
    private Button exportPdfBtn;

    @FXML
    private Button exportExcelBtn;

    // ---------- Layout containers ----------
    @FXML
    private VBox mainContent;

    @FXML
    private VBox customerForm;

    @FXML
    private VBox customerTableSection;

    @FXML
    private VBox searchPanel;

    @FXML
    private VBox tableActions;

    @FXML
    private HBox headerBox;

    @FXML
    private HBox topSection;

    @FXML
    private HBox bottomSection;

    @FXML
    private BorderPane mainPane;

    @FXML
    private AnchorPane sidebarPane;

    @FXML
    private ImageView logoImage;

    // ---------- Sidebar ----------
    @FXML
    private Button homeMenu;

    @FXML
    private Button categoryBtn;

    @FXML
    private Button customerBtn;

    @FXML
    private Button supplierBtn;

    @FXML
    private Button orderBtn;

    @FXML
    private Button purchaseBtn;

    @FXML
    private Button paymentBtn;

    @FXML
    private Button deliveryBtn;

    @FXML
    private Button expensesBtn;

    @FXML
    private Button reportBtn;

    @FXML
    private Button settingsBtn;

    @FXML
    private Button profileBtn;

    @FXML
    private Button logoutBtn;

    @FXML
    private Button topLogoutBtn;

    // ---------- Header ----------
    @FXML
    private Label descriptionLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private Label usernameLabel;

    @FXML
    private Label welcomeLabel;

    @FXML
    private HBox userProfileBox;

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final ObservableList<Customer> customerList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colCustomerId.setCellValueFactory(new PropertyValueFactory<>("personId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));

        customerTable.setItems(customerList);

        if (SessionManager.isLoggedIn()) {
            usernameLabel.setText(SessionManager.getCurrentUsername());
        }

        updateBtn.setDisable(true);
        deleteBtn.setDisable(true);

        loadCustomers();
        
        searchField.textProperty().addListener((obs, oldValue, newValue) -> liveSearch(newValue));
        searchField.setOnAction(this::handleSearchCustomer);
    }

    // =====================================================
    //  CRUD
    // =====================================================
    @FXML
    void handleSaveCustomer(ActionEvent event) {
        if (!validateForm()) {
            return;
        }

        Customer customer = new Customer(
                0,
                nameField.getText().trim(),
                phoneField.getText().trim(),
                addressField.getText().trim(),
                emailField.getText().trim()
        );

        try {
            if (customerDAO.saveCustomer(customer)) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Customer saved successfully.");
                clearForm();
                loadCustomers();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Customer could not be saved.");
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    @FXML
    void handleUpdateCustomer(ActionEvent event) {
        if (customerIdField.getText().isBlank()) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a customer from the table first.");
            return;
        }
        if (!validateForm()) {
            return;
        }

        Customer customer = new Customer(
                Integer.parseInt(customerIdField.getText().trim()),
                nameField.getText().trim(),
                phoneField.getText().trim(),
                addressField.getText().trim(),
                emailField.getText().trim()
        );

        try {
            if (customerDAO.updateCustomer(customer)) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Customer updated successfully.");
                clearForm();
                loadCustomers();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Customer could not be updated.");
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    @FXML
    void handleDeleteCustomer(ActionEvent event) {
        if (customerIdField.getText().isBlank()) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a customer from the table first.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete customer " + nameField.getText().trim() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(null);

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.YES) {
            return;
        }

        try {
            if (customerDAO.deleteCustomer(Integer.parseInt(customerIdField.getText().trim()))) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Customer deleted successfully.");
                clearForm();
                loadCustomers();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Customer could not be deleted.");
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    @FXML
    void handleClearFields(ActionEvent event) {
        clearForm();
    }

    @FXML
    void handleSearchCustomer(ActionEvent event) {
        String keyword = searchField.getText().trim();

        if (keyword.isEmpty()) {
            loadCustomers();
            return;
        }

        try {
            List<Customer> result = customerDAO.searchCustomer(keyword);
            customerList.setAll(result);

            if (result.isEmpty()) {
                showAlert(Alert.AlertType.INFORMATION, "No Results",
                        "No customers found for: " + keyword);
            }
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    @FXML
    void handleRefresh(ActionEvent event) {
        searchField.clear();
        clearForm();
        loadCustomers();
    }

    @FXML
    void handleTableClick(MouseEvent event) {
        Customer selected = customerTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        customerIdField.setText(String.valueOf(selected.getPersonId()));
        nameField.setText(selected.getName());
        addressField.setText(selected.getAddress());
        phoneField.setText(selected.getPhone());
        emailField.setText(selected.getEmail());

        saveBtn.setDisable(true);
        updateBtn.setDisable(false);
        deleteBtn.setDisable(false);
    }

    @FXML
    void handlePrint(ActionEvent event) {
        printTable();
    }

    @FXML
    void handleExportPDF(ActionEvent event) {
        printTable();
    }

    @FXML
    void handleExportExcel(ActionEvent event) {
        if (customerList.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Nothing to Export", "The customer table is empty.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Customers");
        chooser.setInitialFileName("customers.csv");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV (opens in Excel)", "*.csv"));

        File file = chooser.showSaveDialog(customerTable.getScene().getWindow());
        if (file == null) {
            return;
        }

        try (PrintWriter writer = new PrintWriter(file, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF'); // BOM so Excel reads UTF-8 correctly
            writer.println("ID,Full Name,Address,Phone,Email");
            for (Customer c : customerList) {
                writer.println(c.getPersonId() + ","
                        + csv(c.getName()) + ","
                        + csv(c.getAddress()) + ","
                        + csv(c.getPhone()) + ","
                        + csv(c.getEmail()));
            }
            showAlert(Alert.AlertType.INFORMATION, "Exported", "Saved to " + file.getAbsolutePath());
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Export Error", e.getMessage());
        }
    }

    // =====================================================
    //  Navigation
    // =====================================================
    @FXML
    void handleDashboard(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Dashboard.fxml");
    }

    @FXML
    void handleCategory(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Category.fxml");
    }
    
    @FXML
    void handleSupplier(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Supplier.fxml");
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        SessionManager.logout();
        navigate(event, "/lk/ijse/nirman/view/MainMenu.fxml");
    }
    
    @FXML
    void handlePurchase(ActionEvent event) {
        navigate(event,"/lk/ijse/nirman/view/Purchase.fxml");
    }
    
    @FXML
    void handleFurniture(ActionEvent event) {
        navigate(event,"/lk/ijse/nirman/view/Furniture.fxml");
    }
    

    private void loadCustomers() {
        try {
            customerList.setAll(customerDAO.getAllCustomers());
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    private boolean validateForm() {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        if (!ValidationUtil.isNotEmpty(name)) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Full name is required.");
            nameField.requestFocus();
            return false;
        }
        if (!ValidationUtil.isNotEmpty(addressField.getText())) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Address is required.");
            addressField.requestFocus();
            return false;
        }
        if (!ValidationUtil.isValidPhone(phone)) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Enter a valid phone number.");
            phoneField.requestFocus();
            return false;
        }
        if (!email.isEmpty() && !ValidationUtil.isValidEmail(email)) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Enter a valid email address.");
            emailField.requestFocus();
            return false;
        }
        return true;
    }
    
    private void liveSearch(String keyword) {
        try {
            if (keyword == null || keyword.trim().isEmpty()) {
                customerList.setAll(customerDAO.getAllCustomers());
            } else {
                customerList.setAll(customerDAO.searchCustomer(keyword.trim()));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void clearForm() {
        customerIdField.clear();
        nameField.clear();
        addressField.clear();
        phoneField.clear();
        emailField.clear();
        customerTable.getSelectionModel().clearSelection();

        saveBtn.setDisable(false);
        updateBtn.setDisable(true);
        deleteBtn.setDisable(true);
    }

    private void printTable() {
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

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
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

    private void showDbError(SQLException e) {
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

    @FXML
    void clickFurnitureCustomer(ActionEvent event) {
        navigate(event, "/lk/ijse/nirman/view/Furniture.fxml");
    }

    @FXML
    void clickInventoryCustomer(ActionEvent event) {

    }

}