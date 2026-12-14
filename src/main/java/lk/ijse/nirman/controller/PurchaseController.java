package lk.ijse.nirman.controller;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import lk.ijse.nirman.dao.FurnitureDAO;
import lk.ijse.nirman.dao.SupplierDAO;
import lk.ijse.nirman.model.Supplier;
import lk.ijse.nirman.util.SearchableCombo;
import lk.ijse.nirman.dto.PurchaseDTO;
import lk.ijse.nirman.dto.PurchaseDetailDTO;
import lk.ijse.nirman.services.PurchaseService;
import lk.ijse.nirman.tm.PurchaseItemTM;
import lk.ijse.nirman.util.SessionManager;
import lk.ijse.nirman.dto.FurnitureDTO;

public class PurchaseController {

    private final PurchaseService purchaseService = new PurchaseService();
    private final ObservableList<PurchaseItemTM> items = FXCollections.observableArrayList();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final FurnitureDAO furnitureDAO = new FurnitureDAO();
    private SearchableCombo.Handle<Supplier> supplierPicker;
    private SearchableCombo.Handle<FurnitureDTO> furniturePicker;
    private String lastReceipt; // lets the last saved purchase still be printed after the form is cleared

    // ---------------------------------------------------------------- navigation helpers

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

    // ---------------------------------------------------------------- FXML fields

    @FXML private TextField purchaseDateField;
    @FXML private ComboBox<Supplier> supplierField;
    @FXML private TextField notesField;
    @FXML private TableView<PurchaseItemTM> purchaseTable;
    @FXML private Label totalLabel;

    @FXML private Button addItemBtn;
    @FXML private VBox categoryTableSection;
    @FXML private Button clearBtn;

    @FXML private TableColumn<PurchaseItemTM, Void> colActionPurchase;
    @FXML private TableColumn<PurchaseItemTM, String> colFurniturePurchase;
    @FXML private TableColumn<PurchaseItemTM, Integer> colNoPurchase;
    @FXML private TableColumn<PurchaseItemTM, Integer> colQuantityPurchase;
    @FXML private TableColumn<PurchaseItemTM, Double> colTotalPurchase;
    @FXML private TableColumn<PurchaseItemTM, Double> colUnitCostPurchase;

    @FXML private Button deleteBtn;
    @FXML private Label descriptionLabel;
    @FXML private ComboBox<FurnitureDTO> furnitureField;
    @FXML private HBox headerBox;
    @FXML private VBox mainContent;
    @FXML private BorderPane mainPane;
    @FXML private Button printBtn;
    @FXML private TextField purchaseIDField;
    @FXML private TextField quantityField;
    @FXML private Label roleLabel;
    @FXML private Button saveBtn;
    @FXML private Button topLogoutBtn;
    @FXML private TextField unitCostField;
    @FXML private HBox userProfileBox;
    @FXML private Label usernameLabel;
    @FXML private Label welcomeLabel;

    // ---------------------------------------------------------------- initialisation

    @FXML
    public void initialize() {
        colNoPurchase.setCellValueFactory(new PropertyValueFactory<>("no"));
        colFurniturePurchase.setCellValueFactory(new PropertyValueFactory<>("furnitureName"));
        colQuantityPurchase.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colUnitCostPurchase.setCellValueFactory(new PropertyValueFactory<>("unitCost"));
        colTotalPurchase.setCellValueFactory(new PropertyValueFactory<>("total"));

        colActionPurchase.setCellFactory(col -> new TableCell<>() {
            private final Button removeBtn = new Button("Remove");
            {
                removeBtn.setOnAction(e -> removeItem(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(empty ? null : removeBtn);
            }
        });

        purchaseTable.setItems(items);
        setupPickers();
        purchaseIDField.setEditable(false);
        showLoggedInUser();
        resetHeaderFields();
        updateTotal();
    }

    /** Searchable dropdowns so the user never has to leave this page to look up an ID. */
    private void setupPickers() {
        supplierPicker = SearchableCombo.install(supplierField, sup ->
                sup.getSupplierId() + " - " + sup.getName());
        furniturePicker = SearchableCombo.install(furnitureField, f ->
                f.getFurnitureId() + " | " + f.getCode() + " - " + f.getName());

        // choosing a furniture item suggests its current cost price
        furnitureField.valueProperty().addListener((obs, oldItem, item) -> {
            if (item == null || furniturePicker.isBusy()) {
                return; // cleared / filtered / reloaded by code, not chosen by the user
            }
            unitCostField.setText(String.format("%.2f", item.getCostPrice()));
            if (furnitureField.getEditor().isFocused() || furnitureField.isShowing()) {
                // move focus only AFTER JavaFX has finished applying the selection; doing it inside
                // the listener makes the editor commit its old text and wipe the choice
                Platform.runLater(quantityField::requestFocus);
            }
        });

        loadPickerData();
    }

    private void loadPickerData() {
        try {
            supplierPicker.setItems(supplierDAO.getAll());
            furniturePicker.setItems(furnitureDAO.getAll());
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Could not load suppliers/furniture: " + e.getMessage());
        }
    }

    private void showLoggedInUser() {
        String username = SessionManager.getCurrentUsername();
        usernameLabel.setText(username == null ? "Guest" : username);
        roleLabel.setText(lk.ijse.nirman.util.UserRole.currentDisplayName());
    }

    private void resetHeaderFields() {
        purchaseDateField.setText(LocalDate.now().toString());
        purchaseIDField.setText("(auto)"); // purchase_id is generated by the database on save
    }

    // ---------------------------------------------------------------- core purchase logic

        @FXML
    void handleAddItemPurchase(ActionEvent event) {
        FurnitureDTO pickedFurniture = furniturePicker.getSelected();
        String qtyText = quantityField.getText().trim();
        String costText = unitCostField.getText().trim();

        if (pickedFurniture == null || qtyText.isEmpty() || costText.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing Data", "Select a furniture item from the list and enter quantity and unit cost.");
            return;
        }

        int quantity;
        double unitCost;
        try {
            quantity = Integer.parseInt(qtyText);
            unitCost = Double.parseDouble(costText);
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Invalid Number", "Quantity must be a whole number and unit cost a valid amount.");
            return;
        }
        if (quantity <= 0 || unitCost <= 0) {
            showAlert(Alert.AlertType.WARNING, "Invalid Value", "Quantity and unit cost must be greater than zero.");
            return;
        }

        // Furniture can be entered as the code (F001) or the numeric ID
        int furnitureId;
        String furnitureName;
        try {
            FurnitureDTO furniture = furnitureDAO.findById(pickedFurniture.getFurnitureId());
            if (furniture == null) {
                showAlert(Alert.AlertType.WARNING, "Not Found", "\"" + pickedFurniture.getName() + "\" is no longer available.");
                loadPickerData();
                return;
            }
            furnitureId = furniture.getFurnitureId();
            furnitureName = furniture.getName();
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
            return;
        }

        // purchase_items has one row per furniture item, so merge duplicates (latest unit cost wins)
        for (PurchaseItemTM existing : items) {
            if (existing.getFurnitureId() == furnitureId) {
                existing.setQuantity(existing.getQuantity() + quantity);
                existing.setUnitCost(unitCost);
                purchaseTable.refresh();
                updateTotal();
                clearItemInputs();
                return;
            }
        }

        items.add(new PurchaseItemTM(items.size() + 1, furnitureId, furnitureName, quantity, unitCost));
        updateTotal();
        clearItemInputs();
    }

    @FXML
    void handleDeletePurchase(ActionEvent event) {
        PurchaseItemTM selected = purchaseTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a row to delete.");
            return;
        }
        removeItem(selected);
    }

    private void removeItem(PurchaseItemTM item) {
        items.remove(item);
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setNo(i + 1);
        }
        purchaseTable.refresh();
        updateTotal();
    }

    @FXML
    void handleClearPurchase(ActionEvent event) {
        items.clear();
        supplierPicker.clear();
        notesField.clear();
        clearItemInputs();
        resetHeaderFields();
        updateTotal();
    }

    @FXML
    void handleSavePurchase(ActionEvent event) {
        if (items.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Empty Purchase", "Add at least one item before saving.");
            return;
        }

        Supplier pickedSupplier = supplierPicker.getSelected();
        if (pickedSupplier == null) {
            showAlert(Alert.AlertType.WARNING, "Invalid Supplier", "Select a supplier from the list.");
            return;
        }
        int supplierId = pickedSupplier.getSupplierId();

        LocalDate date;
        try {
            date = LocalDate.parse(purchaseDateField.getText().trim());
        } catch (DateTimeParseException e) {
            showAlert(Alert.AlertType.WARNING, "Invalid Date", "Use the format yyyy-MM-dd.");
            return;
        }

        try {
            if (!purchaseService.supplierExists(supplierId)) {
                showAlert(Alert.AlertType.WARNING, "Not Found", "No supplier with ID " + supplierId + ".");
                return;
            }

            List<PurchaseDetailDTO> details = new ArrayList<>();
            for (PurchaseItemTM item : items) {
                details.add(new PurchaseDetailDTO(item.getFurnitureId(), item.getQuantity(), item.getUnitCost()));
            }

            if (!SessionManager.isLoggedIn()) {
                showAlert(Alert.AlertType.ERROR, "Not Logged In", "Please log in again before saving a purchase.");
                return;
            }

            PurchaseDTO purchase = new PurchaseDTO(date.atTime(LocalTime.now()), supplierId,
                    SessionManager.getUserId(), calculateTotal(), notesField.getText(), details);

            int purchaseId = purchaseService.savePurchase(purchase);
            if (purchaseId > 0) {
                lastReceipt = buildReceipt(String.valueOf(purchaseId));
                showAlert(Alert.AlertType.INFORMATION, "Saved", "Purchase " + purchaseId + " saved.");
                handleClearPurchase(event);
                loadPickerData(); // stock/cost figures changed
            } else {
                showAlert(Alert.AlertType.ERROR, "Save Failed", "The purchase could not be saved. No changes were made.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    @FXML
    void handlePrintPurchase(ActionEvent event) {
        String text = !items.isEmpty() ? buildReceipt("UNSAVED") : lastReceipt;
        if (text == null) {
            showAlert(Alert.AlertType.WARNING, "Nothing to Print", "Add items or save a purchase first.");
            return;
        }

        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            showAlert(Alert.AlertType.ERROR, "Printer", "No printer is available.");
            return;
        }

        Label page = new Label(text);
        page.setFont(Font.font("Monospaced", 10));
        page.setPadding(new Insets(24));

        Stage stage = (Stage) printBtn.getScene().getWindow();
        if (job.showPrintDialog(stage)) {
            if (job.printPage(page)) {
                job.endJob();
            } else {
                showAlert(Alert.AlertType.ERROR, "Printer", "Printing failed.");
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    private double calculateTotal() {
        double total = 0;
        for (PurchaseItemTM item : items) {
            total += item.getTotal();
        }
        return total;
    }

    private void updateTotal() {
        totalLabel.setText(String.format("Rs. %.2f", calculateTotal()));
    }

    private void clearItemInputs() {
        furniturePicker.clear();
        quantityField.clear();
        unitCostField.clear();
        furnitureField.requestFocus();
    }

    private String buildReceipt(String purchaseId) {
        StringBuilder sb = new StringBuilder();
        sb.append("PURCHASE RECEIPT\n");
        sb.append("Purchase ID : ").append(purchaseId).append('\n');
        sb.append("Date        : ").append(purchaseDateField.getText()).append('\n');
        Supplier receiptSupplier = supplierPicker.getSelected();
        sb.append("Supplier    : ").append(receiptSupplier == null ? "" : receiptSupplier.getSupplierId()
                + " - " + receiptSupplier.getName()).append("\n\n");
        sb.append(String.format("%-3s %-20s %5s %10s %12s%n", "No", "Item", "Qty", "Unit", "Total"));
        sb.append("-".repeat(54)).append('\n');
        for (PurchaseItemTM item : items) {
            String name = item.getFurnitureName();
            if (name.length() > 20) {
                name = name.substring(0, 20);
            }
            sb.append(String.format("%-3d %-20s %5d %10.2f %12.2f%n",
                    item.getNo(), name, item.getQuantity(), item.getUnitCost(), item.getTotal()));
        }
        sb.append("-".repeat(54)).append('\n');
        sb.append(String.format("%-40s %13.2f%n", "GRAND TOTAL", calculateTotal()));
        return sb.toString();
    }

    // ---------------------------------------------------------------- navigation handlers
    // Page-to-page navigation is done by the shared Sidebar (SidebarController).
    // Only the top Logout button of this page is handled here.

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        if (!items.isEmpty()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "The current purchase is not saved. Log out anyway?");
            confirm.setTitle("Unsaved Purchase");
            confirm.setHeaderText(null);
            Optional<javafx.scene.control.ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != javafx.scene.control.ButtonType.OK) {
                return;
            }
        }
        SessionManager.logout();
        navigate(event, "/lk/ijse/nirman/view/MainMenu.fxml");
    }
}