package lk.ijse.nirman.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.print.PrinterJob;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import lk.ijse.nirman.dao.CategoryDAO;
import lk.ijse.nirman.model.Category;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class CategoryController implements Initializable {

    private static final String DASHBOARD_VIEW = "/lk/ijse/nirman/view/Dashboard.fxml";
    private static final String CATEGORY_VIEW = "/lk/ijse/nirman/view/Category.fxml";
    private static final String LOGIN_VIEW = "/lk/ijse/nirman/view/MainMenu.fxml";

    private static final int MAX_NAME = 100;
    private static final int MAX_DESCRIPTION = 255;

    @FXML private BorderPane mainPane;

    @FXML private TextField CategoryIdField;
    @FXML private TextField CategorynameField;
    @FXML private TextArea CategoryDescriptionField;

    @FXML private Button saveBtn;
    @FXML private Button updateBtn;
    @FXML private Button deleteBtn;
    @FXML private Button clearBtn;

    @FXML private TableView<Category> categoryTable;
    @FXML private TableColumn<Category, Integer> colCategoryId;
    @FXML private TableColumn<Category, String> colNameCategory;
    @FXML private TableColumn<Category, String> colDescriptionCategory;

    @FXML private ImageView uploadImageCategory;

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final ObservableList<Category> categories = FXCollections.observableArrayList();
    private Image defaultImage;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colCategoryId.setCellValueFactory(new PropertyValueFactory<>("categoryId"));
        colNameCategory.setCellValueFactory(new PropertyValueFactory<>("name"));
        colDescriptionCategory.setCellValueFactory(new PropertyValueFactory<>("description"));
        categoryTable.setItems(categories);

//        Update &  Delete
        updateBtn.disableProperty().bind(categoryTable.getSelectionModel().selectedItemProperty().isNull());
        deleteBtn.disableProperty().bind(categoryTable.getSelectionModel().selectedItemProperty().isNull());
        saveBtn.disableProperty().bind(categoryTable.getSelectionModel().selectedItemProperty().isNotNull());

        categoryTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                fillForm(selected);
            }
        });

        defaultImage = uploadImageCategory.getImage();
        uploadImageCategory.setOnMouseClicked(e -> chooseImage());

        loadTable();
    }
    
    @FXML
    void handleSaveCategory(ActionEvent event) {
        Category category = readForm();
        if (category == null) {
            return;
        }
        try {
            if (categoryDAO.existsByName(category.getName(), 0)) {
                showAlert(Alert.AlertType.WARNING, "Duplicate Category",
                        "A category named \"" + category.getName() + "\" already exists.");
                CategorynameField.requestFocus();
                return;
            }
            if (categoryDAO.save(category)) {
                showAlert(Alert.AlertType.INFORMATION, "Saved", "Category saved successfully.");
                resetAll();
            } else {
                showAlert(Alert.AlertType.ERROR, "Save Failed", "The category could not be saved.");
            }
        } catch (SQLException e) {
            showDbError("saving", e);
        }
    }
    
    private static final String CUSTOMER_VIEW = "/lk/ijse/nirman/view/Customer.fxml";

    @FXML
    void handleCustomer(ActionEvent event) {
        navigate(CUSTOMER_VIEW);
    }
    
    private static final String SUPPLIER_VIEW = "/lk/ijse/nirman/view/Supplier.fxml";
    
    @FXML
    void handleSupplier(ActionEvent event) {
        navigate(SUPPLIER_VIEW);
    }
    

    @FXML
    void handleUpdateCategory(ActionEvent event) {
        Category selected = categoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a category from the table first.");
            return;
        }
        Category category = readForm();
        if (category == null) {
            return;
        }
        category.setCategoryId(selected.getCategoryId());
        try {
            if (categoryDAO.existsByName(category.getName(), category.getCategoryId())) {
                showAlert(Alert.AlertType.WARNING, "Duplicate Category",
                        "Another category named \"" + category.getName() + "\" already exists.");
                CategorynameField.requestFocus();
                return;
            }
            if (categoryDAO.update(category)) {
                showAlert(Alert.AlertType.INFORMATION, "Updated", "Category updated successfully.");
                resetAll();
            } else {
                showAlert(Alert.AlertType.ERROR, "Update Failed", "The category was not found or could not be updated.");
            }
        } catch (SQLException e) {
            showDbError("updating", e);
        }
    }

    @FXML
    void handleDeleteCategory(ActionEvent event) {
        Category selected = categoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a category from the table first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete category \"" + selected.getName() + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(null);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.YES) {
            return;
        }
        try {
            if (categoryDAO.delete(selected.getCategoryId())) {
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Category deleted successfully.");
                resetAll();
            } else {
                showAlert(Alert.AlertType.ERROR, "Delete Failed", "The category was not found.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            showAlert(Alert.AlertType.WARNING, "Category In Use",
                    "This category is used by other records (e.g. products) and cannot be deleted.");
        } catch (SQLException e) {
            showDbError("deleting", e);
        }
    }

    @FXML
    void handleClearFieldsCategory(ActionEvent event) {
        clearForm();
    }

    @FXML
    void handleRefresh(ActionEvent event) {
        resetAll();
    }

    @FXML
    void handleTableClick(MouseEvent event) {
        Category selected = categoryTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            fillForm(selected);
        }
    }

    // Print&Export

    @FXML
    void handlePrint(ActionEvent event) {
        if (categories.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Nothing to Print", "The category list is empty.");
            return;
        }
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            showAlert(Alert.AlertType.ERROR, "Print Failed", "No printer is available.");
            return;
        }
        if (job.showPrintDialog(mainPane.getScene().getWindow())) {
            if (job.printPage(categoryTable)) {
                job.endJob();
            } else {
                showAlert(Alert.AlertType.ERROR, "Print Failed", "The page could not be printed.");
            }
        }
    }

//    Export & Open in  EXCEL
    @FXML
    void handleExportExcel(ActionEvent event) {
        if (categories.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Nothing to Export", "The category list is empty.");
            return;
        }
        File file = chooseSaveFile("Export Categories", "categories.csv", "CSV (Excel) files", "*.csv");
        if (file == null) {
            return;
        }
        StringBuilder sb = new StringBuilder("\uFEFFCategory ID,Category Name,Description\r\n");
        for (Category c : categories) {
            sb.append(c.getCategoryId()).append(',')
              .append(csv(c.getName())).append(',')
              .append(csv(c.getDescription())).append("\r\n");
        }
        try {
            Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
            showAlert(Alert.AlertType.INFORMATION, "Exported", "Saved to:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Export Failed", e.getMessage());
        }
    }

//    PDF
    @FXML
    void handleExportPDF(ActionEvent event) {
        if (categories.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Nothing to Export", "The category list is empty.");
            return;
        }
        File file = chooseSaveFile("Export Categories", "categories.pdf", "PDF files", "*.pdf");
        if (file == null) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add("Category List");
        lines.add("");
        lines.add(String.format("%-5s %-25s %s", "ID", "Name", "Description"));
        lines.add("-".repeat(78));
        for (Category c : categories) {
            lines.add(String.format("%-5s %-25s %s",
                    c.getCategoryId(), fit(c.getName(), 25), fit(c.getDescription(), 46)));
        }
        try {
            Files.write(file.toPath(), buildPdf(lines));
            showAlert(Alert.AlertType.INFORMATION, "Exported", "Saved to:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Export Failed", e.getMessage());
        }
    }

    // Navigations

    @FXML
    void handleDashboard(ActionEvent event) {
        navigate(DASHBOARD_VIEW);
    }
    
    private static final String PURCHASE_VIEW = "/lk/ijse/nirman/view/Purchase.fxml";
    
    @FXML
    void handlePurchase(ActionEvent event) {
        navigate(PURCHASE_VIEW);
    }

//    private static final String CATEGORY_VIEW = "/lk/ijse/nirman/view/Category.fxml";

    @FXML
    void handleCategory(ActionEvent event) {
        navigate(CATEGORY_VIEW);
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Do you want to log out?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Logout");
        confirm.setHeaderText(null);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.YES) {
            lk.ijse.nirman.util.SessionManager.logout();
            navigate(LOGIN_VIEW);
        }
    }

    private void navigate(String fxmlPath) {
        URL url = getClass().getResource(fxmlPath);
        if (url == null) {
            showAlert(Alert.AlertType.ERROR, "Navigation Error", "View not found: " + fxmlPath
                    + "\nUpdate the path constants at the top of CategoryController.");
            return;
        }
        try {
            Parent root = FXMLLoader.load(url);
            Stage stage = (Stage) mainPane.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Navigation Error", e.getMessage());
        }
    }

    // Helpers

    private void loadTable() {
        try {
            categories.setAll(categoryDAO.getAll());
        } catch (SQLException e) {
            showDbError("loading", e);
        }
    }

//make categoryID 0
    private Category readForm() {
        String name = CategorynameField.getText() == null ? "" : CategorynameField.getText().trim();
        String description = CategoryDescriptionField.getText() == null ? "" : CategoryDescriptionField.getText().trim();

        if (name.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Category name is required.");
            CategorynameField.requestFocus();
            return null;
        }
        if (name.length() > MAX_NAME) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Category name must be at most " + MAX_NAME + " characters.");
            CategorynameField.requestFocus();
            return null;
        }
        if (description.length() > MAX_DESCRIPTION) {
            showAlert(Alert.AlertType.WARNING, "Validation",
                    "Description must be at most " + MAX_DESCRIPTION + " characters (currently " + description.length() + ").");
            CategoryDescriptionField.requestFocus();
            return null;
        }
        return new Category(0, name, description);
    }

    private void fillForm(Category c) {
        CategoryIdField.setText(String.valueOf(c.getCategoryId()));
        CategorynameField.setText(c.getName());
        CategoryDescriptionField.setText(c.getDescription());
    }

    private void clearForm() {
        categoryTable.getSelectionModel().clearSelection();
        CategoryIdField.clear();
        CategorynameField.clear();
        CategoryDescriptionField.clear();
        uploadImageCategory.setImage(defaultImage);
        CategorynameField.requestFocus();
    }

    private void resetAll() {
        loadTable();
        clearForm();
    }

    private void chooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose Category Image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = chooser.showOpenDialog(mainPane.getScene().getWindow());
        if (file != null) {
            uploadImageCategory.setImage(new Image(file.toURI().toString()));
        }
    }

    private File chooseSaveFile(String title, String name, String desc, String pattern) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.setInitialFileName(name);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(desc, pattern));
        return chooser.showSaveDialog(mainPane.getScene().getWindow());
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showDbError(String action, SQLException e) {
        e.printStackTrace();
        showAlert(Alert.AlertType.ERROR, "Database Error",
                "Error while " + action + " categories:\n" + e.getMessage());
    }

    private static String csv(String value) {
        String v = value == null ? "" : value;
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    private static String fit(String value, int max) {
        String v = value == null ? "" : value.replaceAll("[\\r\\n]+", " ");
        v = v.replaceAll("[^\\x20-\\x7E]", "?");
        return v.length() > max ? v.substring(0, max - 3) + "..." : v;
    }

    private static String pdfEscape(String s) {
        return s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

//    multi page pdf
    private static byte[] buildPdf(List<String> lines) {
        final int perPage = 48;
        int pageCount = Math.max(1, (lines.size() + perPage - 1) / perPage);

        StringBuilder sb = new StringBuilder("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageCount; i++) {
            kids.append(4 + 2 * i).append(" 0 R ");
        }

        offsets.add(sb.length());
        sb.append("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        offsets.add(sb.length());
        sb.append("2 0 obj\n<< /Type /Pages /Kids [ ").append(kids).append("] /Count ").append(pageCount).append(" >>\nendobj\n");
        offsets.add(sb.length());
        sb.append("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");

        for (int p = 0; p < pageCount; p++) {
            StringBuilder content = new StringBuilder("BT\n/F1 10 Tf\n14 TL\n50 800 Td\n");
            int from = p * perPage;
            int to = Math.min(lines.size(), from + perPage);
            for (int i = from; i < to; i++) {
                content.append('(').append(pdfEscape(lines.get(i))).append(") Tj\nT*\n");
            }
            content.append("ET");

            int pageObj = 4 + 2 * p;
            int contentObj = pageObj + 1;
            offsets.add(sb.length());
            sb.append(pageObj).append(" 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] ")
              .append("/Resources << /Font << /F1 3 0 R >> >> /Contents ").append(contentObj).append(" 0 R >>\nendobj\n");
            offsets.add(sb.length());
            sb.append(contentObj).append(" 0 obj\n<< /Length ").append(content.length()).append(" >>\nstream\n")
              .append(content).append("\nendstream\nendobj\n");
        }

        int xrefPos = sb.length();
        int total = offsets.size() + 1;
        sb.append("xref\n0 ").append(total).append("\n0000000000 65535 f \n");
        for (int off : offsets) {
            sb.append(String.format("%010d 00000 n \n", off));
        }
        sb.append("trailer\n<< /Size ").append(total).append(" /Root 1 0 R >>\nstartxref\n")
          .append(xrefPos).append("\n%%EOF");
        return sb.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    @FXML
    void handleFurnitureCategory(ActionEvent event) {
        navigate("/lk/ijse/nirman/view/Furniture.fxml");
    }

    @FXML
    void handleInventoryCategory(ActionEvent event) {

    }

}