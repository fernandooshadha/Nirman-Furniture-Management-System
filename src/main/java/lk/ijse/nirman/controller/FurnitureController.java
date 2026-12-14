package lk.ijse.nirman.controller;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import org.kordamp.ikonli.javafx.FontIcon;

import lk.ijse.nirman.dao.CategoryDAO;
import lk.ijse.nirman.dao.FurnitureDAO;
import lk.ijse.nirman.dto.FurnitureDTO;
import lk.ijse.nirman.model.Category;

public class FurnitureController implements Initializable {

    // ================= FXML VARIABLES =================

    @FXML private BorderPane mainPane;
    @FXML private VBox mainContent;
    @FXML private HBox headerBox;
    @FXML private Label welcomeLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;
    @FXML private Button topLogoutBtn;

    // toolbar
    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterCategoryComboBox;
    @FXML private Button refreshBtn;
    @FXML private Button addNewFurnitureBtn;

    // table
    @FXML private VBox tableContainer;
    @FXML private TableView<FurnitureDTO> furnitureTable;
    @FXML private TableColumn<FurnitureDTO, String> colFurnitureId;
    @FXML private TableColumn<FurnitureDTO, String> colImage;
    @FXML private TableColumn<FurnitureDTO, String> colName;
    @FXML private TableColumn<FurnitureDTO, String> colCategory;
    @FXML private TableColumn<FurnitureDTO, String> colBrand;
    @FXML private TableColumn<FurnitureDTO, Integer> colQuantity;
    @FXML private TableColumn<FurnitureDTO, Double> colPrice;
    @FXML private TableColumn<FurnitureDTO, String> colStatus;
    @FXML private TableColumn<FurnitureDTO, FurnitureDTO> colActions;
    @FXML private Label tableInfoLabel;
    @FXML private Label totalFurnitureLabel;

    // details form
    @FXML private VBox detailsContainer;
    @FXML private ImageView furnitureImageView;
    @FXML private Button uploadImageBtn;
    @FXML private TextField furnitureIdField;
    @FXML private TextField furnitureNameField;
    @FXML private ComboBox<String> categoryComboBox;
    @FXML private TextField brandField;
    @FXML private TextField quantityField;
    @FXML private TextField priceField;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private Button saveBtn;
    @FXML private Button updateBtn;
    @FXML private Button clearBtn;

    // ================= VARIABLES =================

    private static final String ALL_CATEGORIES = "All Categories";
    private static final Path IMAGE_DIR = Paths.get("furniture-images");
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.##");

    private final FurnitureDAO furnitureDAO = new FurnitureDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    private final ObservableList<FurnitureDTO> furnitureList = FXCollections.observableArrayList();
    private final Map<String, Integer> categoryIds = new LinkedHashMap<>();

    private FurnitureDTO selectedFurniture;   // row currently loaded in the form (null = new item)
    private File selectedImageFile;           // image picked with "Upload Image" but not saved yet

    // ================= INITIALIZE =================

    @Override
    public void initialize(URL url, ResourceBundle rb) {

        setupTable();
        loadCategories();
        loadStatuses();
        configureButtons();

        loadTable();
        clearForm();
    }

    // ================= TABLE SETUP =================

    private void setupTable() {

        colFurnitureId.setCellValueFactory(new PropertyValueFactory<>("code"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colBrand.setCellValueFactory(new PropertyValueFactory<>("brand"));
        colQuantity.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colImage.setCellValueFactory(new PropertyValueFactory<>("imagePath"));
        colActions.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));

        // thumbnail
        colImage.setCellFactory(col -> new TableCell<FurnitureDTO, String>() {
            private final ImageView view = new ImageView();

            {
                view.setFitWidth(60);
                view.setFitHeight(46);
                view.setPreserveRatio(true);
                setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(String path, boolean empty) {
                super.updateItem(path, empty);
                setText(null);
                Image image = empty ? null : loadImage(path, 120, 92);
                view.setImage(image);
                setGraphic(image == null ? null : view);
            }
        });

        // price: 125,000
        colPrice.setCellFactory(col -> new TableCell<FurnitureDTO, Double>() {
            @Override
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : MONEY.format(price));
            }
        });

        // status badge (classes defined in Furniture.css)
        colStatus.setCellFactory(col -> new TableCell<FurnitureDTO, String>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                badge.setText(status);
                badge.getStyleClass().setAll("status-badge", statusStyle(status));
                setGraphic(badge);
            }
        });

        // action buttons: view / edit / delete
        colActions.setCellFactory(col -> new TableCell<FurnitureDTO, FurnitureDTO>() {
            private final Button viewBtn = iconButton("fas-eye", "action-view");
            private final Button editBtn = iconButton("fas-pen", "action-edit");
            private final Button deleteBtn = iconButton("fas-trash-alt", "action-delete");
            private final HBox box = new HBox(6, viewBtn, editBtn, deleteBtn);

            {
                box.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(FurnitureDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                viewBtn.setOnAction(e -> furnitureTable.getSelectionModel().select(item));
                editBtn.setOnAction(e -> {
                    furnitureTable.getSelectionModel().select(item);
                    furnitureNameField.requestFocus();
                });
                deleteBtn.setOnAction(e -> deleteFurniture(item));
                setGraphic(box);
            }
        });

        // column widths follow the table width
        bindWidth(colFurnitureId, 0.08);
        bindWidth(colImage, 0.11);
        bindWidth(colName, 0.15);
        bindWidth(colCategory, 0.11);
        bindWidth(colBrand, 0.12);
        bindWidth(colQuantity, 0.06);
        bindWidth(colPrice, 0.11);
        bindWidth(colStatus, 0.10);
        bindWidth(colActions, 0.11);

        // rows must be taller than the 46px thumbnail or it gets clipped
        furnitureTable.setFixedCellSize(58);

        furnitureTable.setItems(furnitureList);
        furnitureTable.setPlaceholder(new Label("No furniture found"));

        // click a row -> show it in the form
        furnitureTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldItem, item) -> {
                    if (item != null) {
                        showFurniture(item);
                    }
                });
    }

    private void bindWidth(TableColumn<?, ?> column, double fraction) {
        column.prefWidthProperty().bind(furnitureTable.widthProperty().multiply(fraction));
    }

    private Button iconButton(String iconLiteral, String styleClass) {
        FontIcon icon = new FontIcon(iconLiteral);
        icon.setIconSize(13);
        icon.setIconColor(Color.WHITE);

        Button button = new Button();
        button.setGraphic(icon);
        button.getStyleClass().addAll("action-btn", styleClass);
        return button;
    }

    private String statusStyle(String status) {
        switch (status) {
            case "Out of Stock":
                return "status-out-of-stock";
            case "Discontinued":
                return "status-low-stock";
            default:
                return "status-in-stock";
        }
    }

    // ================= COMBOBOXES =================

    private void loadCategories() {

        categoryIds.clear();

        try {
            for (Category c : categoryDAO.getAll()) {
                categoryIds.put(c.getName(), c.getCategoryId());
            }
        } catch (SQLException e) {
            showDbError(e);
        }

        categoryComboBox.setItems(FXCollections.observableArrayList(categoryIds.keySet()));

        List<String> filterItems = new ArrayList<>();
        filterItems.add(ALL_CATEGORIES);
        filterItems.addAll(categoryIds.keySet());

        filterCategoryComboBox.setItems(FXCollections.observableArrayList(filterItems));
        filterCategoryComboBox.getSelectionModel().selectFirst();
    }

    private void loadStatuses() {

        statusComboBox.setItems(FXCollections.observableArrayList(
                "Available", "Out of Stock", "Discontinued"));
        statusComboBox.getSelectionModel().selectFirst();
    }

    // ================= BUTTONS =================

    private void configureButtons() {

        uploadImageBtn.setOnAction(this::handleUploadImage);
        clearBtn.setOnAction(this::handleClear);
        refreshBtn.setOnAction(this::handleRefresh);
        saveBtn.setOnAction(this::handleSave);
        updateBtn.setOnAction(this::handleUpdate);
        addNewFurnitureBtn.setOnAction(this::handleAddNewFurniture);

        searchField.textProperty().addListener((obs, oldValue, newValue) -> loadTable());
        filterCategoryComboBox.valueProperty().addListener((obs, oldValue, newValue) -> loadTable());
    }

    private void updateButtonStates() {
        boolean editing = selectedFurniture != null;
        saveBtn.setDisable(editing);
        updateBtn.setDisable(!editing);
    }

    // ================= LOAD TABLE =================

    private void loadTable() {

        try {
            String selectedCategory = filterCategoryComboBox.getValue();
            int categoryId = (selectedCategory == null || ALL_CATEGORIES.equals(selectedCategory))
                    ? 0
                    : categoryIds.getOrDefault(selectedCategory, 0);

            List<FurnitureDTO> rows = furnitureDAO.search(searchField.getText(), categoryId);
            furnitureList.setAll(rows);

            tableInfoLabel.setText(rows.isEmpty()
                    ? "Showing 0 entries"
                    : "Showing 1 to " + rows.size() + " of " + rows.size() + " entries");
            totalFurnitureLabel.setText("Total: " + furnitureDAO.getCount());

        } catch (SQLException e) {
            showDbError(e);
        }
    }

    // ================= IMAGE UPLOAD =================

    @FXML
    private void handleUploadImage(ActionEvent event) {

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Furniture Image");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"));

        Stage stage = (Stage) uploadImageBtn.getScene().getWindow();
        File file = fileChooser.showOpenDialog(stage);

        if (file == null) {
            return;
        }

        Image image = new Image(file.toURI().toString(), 360, 210, true, true);

        if (image.isError()) {
            showAlert(Alert.AlertType.ERROR, "Image Error", "Unable to load selected image.");
            return;
        }

        furnitureImageView.setImage(image);
        selectedImageFile = file;
    }

    /** Copies the chosen image into ./furniture-images and returns its ABSOLUTE path (or null). */
    private String storeSelectedImage() throws IOException {

        if (selectedImageFile == null) {
            return null;
        }

        Path dir = IMAGE_DIR.toAbsolutePath();
        Files.createDirectories(dir);

        String safeName = selectedImageFile.getName().replaceAll("[^A-Za-z0-9._-]", "_");
        Path target = dir.resolve(System.currentTimeMillis() + "_" + safeName);

        Files.copy(selectedImageFile.toPath(), target, StandardCopyOption.REPLACE_EXISTING);

        return target.toString().replace('\\', '/');
    }

    private Image loadImage(String path, double width, double height) {

        if (path == null || path.trim().isEmpty()) {
            return null;
        }

        File file = new File(path);

        // old records may hold a relative path: resolve it against the working directory
        if (!file.isAbsolute()) {
            file = Paths.get("").toAbsolutePath().resolve(path).toFile();
        }

        if (!file.exists()) {
            System.out.println("Image not found: " + file.getAbsolutePath());
            return null;
        }

        Image image = new Image(file.toURI().toString(), width, height, true, true);

        if (image.isError()) {
            System.out.println("Image failed to load: " + image.getException());
            return null;
        }

        return image;
    }

    // ================= FORM =================

    @FXML
    private void handleClear(ActionEvent event) {
        clearForm();
    }

    private void clearForm() {

        selectedFurniture = null;
        selectedImageFile = null;

        furnitureTable.getSelectionModel().clearSelection();

        furnitureNameField.clear();
        brandField.clear();
        quantityField.clear();
        priceField.clear();
        categoryComboBox.getSelectionModel().clearSelection();
        statusComboBox.getSelectionModel().selectFirst();
        furnitureImageView.setImage(null);

        try {
            furnitureIdField.setText(furnitureDAO.nextCode());
        } catch (SQLException e) {
            furnitureIdField.clear();
        }

        updateButtonStates();
    }

    /** Fills the form with the selected table row. */
    private void showFurniture(FurnitureDTO f) {

        selectedFurniture = f;
        selectedImageFile = null;

        furnitureIdField.setText(f.getCode());
        furnitureNameField.setText(f.getName());
        categoryComboBox.setValue(f.getCategoryName());
        brandField.setText(f.getBrand());
        quantityField.setText(String.valueOf(f.getQuantity()));
        priceField.setText(BigDecimal.valueOf(f.getPrice()).stripTrailingZeros().toPlainString());
        statusComboBox.setValue(f.getStatus());
        furnitureImageView.setImage(loadImage(f.getImagePath(), 360, 210));

        updateButtonStates();
    }

    /** Builds a DTO from the form fields (call validateInputs() first). */
    private FurnitureDTO readForm() {

        FurnitureDTO f = new FurnitureDTO();

        f.setName(furnitureNameField.getText().trim());
        f.setCategoryId(categoryIds.get(categoryComboBox.getValue()));
        f.setCategoryName(categoryComboBox.getValue());
        f.setBrand(brandField.getText().trim());
        f.setQuantity(Integer.parseInt(quantityField.getText().trim()));
        f.setPrice(Double.parseDouble(priceField.getText().trim()));
        f.setStatus(statusComboBox.getValue() == null ? "Available" : statusComboBox.getValue());

        // columns that are not on this form
        f.setCostPrice(0);
        f.setReorderLevel(5);
        f.setDescription(null);

        return f;
    }

    // ================= SAVE FURNITURE =================

    @FXML
    private void handleSave(ActionEvent event) {

        if (selectedFurniture != null) {
            showAlert(Alert.AlertType.WARNING, "Save Furniture",
                    "This furniture already exists. Use Update, or click Clear / Add New Furniture first.");
            return;
        }

        if (!validateInputs()) {
            return;
        }

        FurnitureDTO f = readForm();

        try {
            if (furnitureDAO.existsByName(f.getName(), 0)) {
                showAlert(Alert.AlertType.WARNING, "Duplicate Furniture",
                        "A furniture item named '" + f.getName() + "' already exists.");
                furnitureNameField.requestFocus();
                return;
            }

            f.setImagePath(storeSelectedImage());

            if (furnitureDAO.save(f)) {
                showAlert(Alert.AlertType.INFORMATION, "Save Furniture",
                        "Furniture saved successfully (" + f.getCode() + ").");
                clearForm();
                loadTable();
            } else {
                showAlert(Alert.AlertType.ERROR, "Save Furniture", "Furniture could not be saved.");
            }

        } catch (SQLException e) {
            showDbError(e);
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Image Error", "Could not store the image: " + e.getMessage());
        }
    }

    // ================= UPDATE FURNITURE =================

    @FXML
    private void handleUpdate(ActionEvent event) {

        if (selectedFurniture == null) {
            showAlert(Alert.AlertType.WARNING, "Update Furniture",
                    "Please select a furniture record from the table first.");
            return;
        }

        if (!validateInputs()) {
            return;
        }

        FurnitureDTO f = readForm();
        f.setFurnitureId(selectedFurniture.getFurnitureId());
        f.setCode(selectedFurniture.getCode());
        f.setCostPrice(selectedFurniture.getCostPrice());
        f.setReorderLevel(selectedFurniture.getReorderLevel());
        f.setDescription(selectedFurniture.getDescription());

        try {
            if (furnitureDAO.existsByName(f.getName(), f.getFurnitureId())) {
                showAlert(Alert.AlertType.WARNING, "Duplicate Furniture",
                        "Another furniture item is already named '" + f.getName() + "'.");
                furnitureNameField.requestFocus();
                return;
            }

            String newImage = storeSelectedImage();
            f.setImagePath(newImage != null ? newImage : selectedFurniture.getImagePath());

            if (furnitureDAO.update(f)) {
                showAlert(Alert.AlertType.INFORMATION, "Update Furniture",
                        "Furniture updated successfully.");
                clearForm();
                loadTable();
            } else {
                showAlert(Alert.AlertType.ERROR, "Update Furniture", "Furniture could not be updated.");
            }

        } catch (SQLException e) {
            showDbError(e);
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Image Error", "Could not store the image: " + e.getMessage());
        }
    }

    // ================= DELETE FURNITURE =================

    private void deleteFurniture(FurnitureDTO f) {

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Furniture");
        confirm.setHeaderText("Delete '" + f.getName() + "'?");
        confirm.setContentText("The item will be removed from the list. Past purchases are not affected.");

        confirm.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            try {
                if (furnitureDAO.softDelete(f.getFurnitureId())) {
                    if (selectedFurniture != null
                            && selectedFurniture.getFurnitureId() == f.getFurnitureId()) {
                        clearForm();
                    }
                    loadTable();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Delete Furniture", "Furniture could not be deleted.");
                }
            } catch (SQLException e) {
                showDbError(e);
            }
        });
    }

    // ================= VALIDATION =================

    private boolean validateInputs() {

        String name = furnitureNameField.getText().trim();

        if (name.isEmpty()) {
            warn("Please enter furniture name.", furnitureNameField);
            return false;
        }

        if (name.length() > 120) {
            warn("Furniture name is too long (maximum 120 characters).", furnitureNameField);
            return false;
        }

        if (categoryComboBox.getValue() == null || !categoryIds.containsKey(categoryComboBox.getValue())) {
            warn("Please select a category.", categoryComboBox);
            return false;
        }

        String brand = brandField.getText().trim();

        if (brand.isEmpty()) {
            warn("Please enter furniture brand.", brandField);
            return false;
        }

        if (brand.length() > 100) {
            warn("Brand is too long (maximum 100 characters).", brandField);
            return false;
        }

        try {
            if (Integer.parseInt(quantityField.getText().trim()) < 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            warn("Please enter a valid quantity (0 or more).", quantityField);
            return false;
        }

        try {
            if (Double.parseDouble(priceField.getText().trim()) <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            warn("Please enter a valid price greater than 0.", priceField);
            return false;
        }

        return true;
    }

    private void warn(String message, Node focusTarget) {
        showAlert(Alert.AlertType.WARNING, "Validation Error", message);
        focusTarget.requestFocus();
    }

    // ================= REFRESH / ADD NEW =================

    @FXML
    private void handleRefresh(ActionEvent event) {

        searchField.clear();
        loadCategories();
        clearForm();
        loadTable();
    }

    @FXML
    private void handleAddNewFurniture(ActionEvent event) {

        clearForm();
        furnitureNameField.requestFocus();
    }

    // ================= LOGOUT =================

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Logout Confirmation");
        alert.setHeaderText("Are you sure you want to logout?");
        alert.setContentText("Your current session will be closed.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                lk.ijse.nirman.util.SessionManager.logout();
                navigate(event, "/lk/ijse/nirman/view/MainMenu.fxml");
            }
        });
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

    // ================= ALERTS =================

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
}