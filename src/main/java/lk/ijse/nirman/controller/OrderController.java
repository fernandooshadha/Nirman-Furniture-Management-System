package lk.ijse.nirman.controller;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import lk.ijse.nirman.dao.BillDAO;
import lk.ijse.nirman.dao.CustomerDAO;
import lk.ijse.nirman.dao.FurnitureDAO;
import lk.ijse.nirman.dao.OrderDAO;
import lk.ijse.nirman.dto.BillDTO;
import lk.ijse.nirman.dto.FurnitureDTO;
import lk.ijse.nirman.dto.OrderDTO;
import lk.ijse.nirman.dto.OrderItemDTO;
import lk.ijse.nirman.model.Customer;
import lk.ijse.nirman.services.OrderService;
import lk.ijse.nirman.services.custom.impl.OrderServiceImpl;
import lk.ijse.nirman.tm.CartItemTM;
import lk.ijse.nirman.util.BillPrinter;
import lk.ijse.nirman.util.CartSession;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SearchableCombo;
import lk.ijse.nirman.util.SessionManager;
import lk.ijse.nirman.util.WhatsAppOrderService;

import java.io.File;
import java.math.BigDecimal;
import java.util.Optional;
import java.sql.SQLException;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class OrderController {

    /** Order number of the most recently placed order (0 = none yet). */
    private int lastOrderId = 0;

    // ---------- FXML fields ----------
    @FXML private Button addToCartBtn;
    @FXML private Button clearBtn;
    @FXML private Button placeOrderBtn;
    @FXML private Button printBtn;
    @FXML private Button whatsappBtn;
    @FXML private Button refreshBtn;
    @FXML private Button searchBtn;
    @FXML private Button topLogoutBtn;

    @FXML private TableView<CartItemTM> orderTable;
    @FXML private TableColumn<CartItemTM, Integer> colNo;
    @FXML private TableColumn<CartItemTM, String> colItem;
    @FXML private TableColumn<CartItemTM, String> colCategory;
    @FXML private TableColumn<CartItemTM, Double> colUnitPrice;
    @FXML private TableColumn<CartItemTM, Integer> colQty;
    @FXML private TableColumn<CartItemTM, Double> colTotal;
    @FXML private TableColumn<CartItemTM, Button> colAction;

    @FXML private ComboBox<Customer> customerField;
    @FXML private ComboBox<FurnitureDTO> furnitureField;
    @FXML private TextField orderDateField;
    @FXML private TextField orderIdField;
    @FXML private TextField quantityField;
    @FXML private TextField unitPriceField;

    @FXML private Label descriptionLabel;
    @FXML private Label discountAmountLabel;
    @FXML private Label discountLabel;
    @FXML private Label grandTotalLabel;
    @FXML private Label roleLabel;
    @FXML private Label subTotalLabel;
    @FXML private Label usernameLabel;
    @FXML private Label welcomeLabel;

    // saved orders (read from the database)
    @FXML private TableView<OrderDTO> savedTable;
    @FXML private TableColumn<OrderDTO, String> colSavedNo;
    @FXML private TableColumn<OrderDTO, String> colSavedCustomer;
    @FXML private TableColumn<OrderDTO, String> colSavedDate;
    @FXML private TableColumn<OrderDTO, BigDecimal> colSavedTotal;
    @FXML private TableColumn<OrderDTO, String> colSavedStatus;

    @FXML private HBox headerBox;
    @FXML private VBox mainContent;
    @FXML private BorderPane mainPane;
    @FXML private VBox orderSection;

    // The cart lives in CartSession (static) so an unfinished order survives switching pages.
    private final ObservableList<CartItemTM> cart = CartSession.getCart();

    private double discountPercent = 0;

    private final FurnitureDAO furnitureDAO = new FurnitureDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final OrderService orderService = new OrderServiceImpl();

    /** Furniture rows already in the cart, keyed by furniture_id as text (same key as CartItemTM). */
    private final Map<String, FurnitureDTO> cartFurniture = CartSession.getCartFurniture();

    // searchable dropdowns - the user picks by name instead of typing an ID from another page
    private SearchableCombo.Handle<Customer> customerPicker;
    private SearchableCombo.Handle<FurnitureDTO> furniturePicker;

    @FXML
    public void initialize() {
        setupPickers();
        setupTable();
        setupSavedTable();
        prepareForm();       // keeps any unfinished cart
        loadSavedOrders();
    }

    private void setupPickers() {
        customerPicker = SearchableCombo.install(customerField, c ->
                c.getPersonId() + " - " + c.getName()
                        + (c.getPhone() == null || c.getPhone().isBlank() ? "" : " (" + c.getPhone() + ")"));
        furniturePicker = SearchableCombo.install(furnitureField, f ->
                f.getFurnitureId() + " | " + f.getCode() + " - " + f.getName()
                        + " | Stock: " + f.getQuantity()
                        + " | " + String.format("%,.2f", f.getPrice()));

        // choosing a furniture item fills in its selling price
        furnitureField.valueProperty().addListener((obs, oldItem, item) -> {
            if (item == null || furniturePicker.isBusy()) {
                return; // cleared / filtered / reloaded by code, not chosen by the user
            }
            unitPriceField.setText(String.format("%.2f", item.getPrice()));
            // jump to Quantity only when the user just picked here, not when the value was
            // committed because focus moved to another field
            if (furnitureField.getEditor().isFocused() || furnitureField.isShowing()) {
                // move focus only AFTER JavaFX has finished applying the selection; doing it inside
                // the listener makes the editor commit its old text and wipe the choice
                Platform.runLater(quantityField::requestFocus);
            }
        });

        loadCustomerOptions();
        loadFurnitureOptions();
    }

    private void loadCustomerOptions() {
        try {
            customerPicker.setItems(customerDAO.getAllCustomers());
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Could not load customers.\n" + e.getMessage());
        }
    }

    private void loadFurnitureOptions() {
        try {
            furniturePicker.setItems(furnitureDAO.getAll());
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Could not load furniture.\n" + e.getMessage());
        }
    }

    private void setupSavedTable() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        colSavedNo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getOrderCode()));
        colSavedCustomer.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                c.getValue().getCustomerName() == null ? "-" : c.getValue().getCustomerName()));
        colSavedDate.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                c.getValue().getOrderDate() == null ? "" : c.getValue().getOrderDate().format(fmt)));
        colSavedTotal.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTotalAmount()));
        colSavedStatus.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getStatus()));
        colSavedTotal.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format("%,.2f", value));
            }
        });
    }

    /** Loads the newest saved orders from the database. */
    private void loadSavedOrders() {
        try {
            List<OrderDTO> orders = orderDAO.getRecentOrders(200);
            savedTable.setItems(FXCollections.observableArrayList(orders));
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Could not load saved orders.\n" + e.getMessage());
        }
    }

    private void setupTable() {
        colNo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getNo()));
        colItem.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getItemName()));
        colCategory.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getCategory()));
        colUnitPrice.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getUnitPrice()));
        colQty.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getQty()));
        colTotal.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTotal()));

        colUnitPrice.setCellFactory(col -> moneyCell());
        colTotal.setCellFactory(col -> moneyCell());

        colAction.setCellFactory(col -> new TableCell<>() {
            private final Button removeBtn = new Button("Remove");

            {
                removeBtn.getStyleClass().add("btn-ghost");
                removeBtn.setOnAction(e -> {
                    CartItemTM item = getTableView().getItems().get(getIndex());
                    removeFromCart(item);
                });
            }

            @Override
            protected void updateItem(Button ignored, boolean empty) {
                super.updateItem(ignored, empty);
                setGraphic(empty ? null : removeBtn);
            }
        });
        colAction.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(null));

        orderTable.setItems(cart);
    }

    private TableCell<CartItemTM, Double> moneyCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format("%,.2f", value));
            }
        };
    }

    @FXML
    void addToCartOnAction(ActionEvent event) {
        FurnitureDTO picked = furniturePicker.getSelected();
        String qtyText = quantityField.getText().trim();
        String priceText = unitPriceField.getText().trim().replace(",", "");

        if (picked == null || qtyText.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Please select a Furniture item from the list and enter the Quantity.");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(qtyText);
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Quantity must be a whole number.");
            return;
        }
        if (qty <= 0) {
            showAlert(Alert.AlertType.WARNING, "Quantity must be greater than 0.");
            return;
        }

        FurnitureDTO furniture;
        try {
            furniture = furnitureDAO.findById(picked.getFurnitureId()); // fresh stock figure
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database error: " + e.getMessage());
            return;
        }
        if (furniture == null) {
            showAlert(Alert.AlertType.WARNING, "\"" + picked.getName() + "\" is no longer available.");
            loadFurnitureOptions();
            return;
        }

        // Unit price is optional: blank = use the catalogue selling price.
        double price;
        if (priceText.isEmpty()) {
            price = furniture.getPrice();
        } else {
            try {
                price = Double.parseDouble(priceText);
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.WARNING, "Unit Price must be a number.");
                return;
            }
        }
        if (price < 0) {
            showAlert(Alert.AlertType.WARNING, "Unit Price cannot be negative.");
            return;
        }

        String key = String.valueOf(furniture.getFurnitureId());

        int alreadyInCart = 0;
        CartItemTM existing = null;
        for (CartItemTM row : cart) {
            if (row.getFurnitureId().equals(key)) {
                existing = row;
                alreadyInCart = row.getQty();
                break;
            }
        }

        if (alreadyInCart + qty > furniture.getQuantity()) {
            showAlert(Alert.AlertType.WARNING, "Only " + furniture.getQuantity() + " x "
                    + furniture.getName() + " in stock (" + alreadyInCart + " already in the cart).");
            return;
        }

        if (existing != null) {
            existing.setQty(existing.getQty() + qty);
            orderTable.refresh();
        } else {
            String category = furniture.getCategoryName() == null ? "-" : furniture.getCategoryName();
            cart.add(new CartItemTM(cart.size() + 1, key, furniture.getName(), category, price, qty));
            cartFurniture.put(key, furniture);
        }
        updateSummary();
        clearItemInputs();
    }

    @FXML
    void clearOnAction(ActionEvent event) {
        resetForm();
    }

    @FXML
    void searchOnAction(ActionEvent event) {
        String key = furnitureField.getEditor().getText().trim().toLowerCase();
        FurnitureDTO picked = furniturePicker.getSelected();
        if (picked != null) {
            key = String.valueOf(picked.getFurnitureId());
        }
        if (key.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Pick or type a furniture item in the Furniture field to search the cart.");
            return;
        }
        for (CartItemTM row : cart) {
            if (row.getFurnitureId().toLowerCase().contains(key)
                    || row.getItemName().toLowerCase().contains(key)) {
                orderTable.getSelectionModel().select(row);
                orderTable.scrollTo(row);
                return;
            }
        }
        showAlert(Alert.AlertType.INFORMATION, "No matching item in the cart.");
    }

    @FXML
    void refreshOnAction(ActionEvent event) {
        orderTable.refresh();
        updateSummary();
        loadSavedOrders();
        loadCustomerOptions();
        loadFurnitureOptions();
    }

    @FXML
    void placeOrderOnAction(ActionEvent event) {
        Customer pickedCustomer = customerPicker.getSelected();

        if (pickedCustomer == null) {
            showAlert(Alert.AlertType.WARNING, "Please select a Customer from the list.");
            return;
        }
        if (cart.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "The cart is empty. Add at least one item.");
            return;
        }

        LocalDate orderDate;
        try {
            orderDate = LocalDate.parse(orderDateField.getText().trim());
        } catch (DateTimeParseException e) {
            showAlert(Alert.AlertType.WARNING, "Order Date must be in the format yyyy-MM-dd.");
            return;
        }

        int customerId = pickedCustomer.getPersonId();

        try {
            Customer customer = customerDAO.getCustomerById(customerId);
            if (customer == null) {
                showAlert(Alert.AlertType.WARNING, "Customer " + customerId + " was not found.");
                return;
            }

            OrderDTO order = new OrderDTO();
            order.setCustomerId(customerId);
            order.setUserId(SessionManager.getCurrentUserId());
            order.setOrderDate(orderDate.equals(LocalDate.now())
                    ? LocalDateTime.now() : orderDate.atStartOfDay());
            order.setStatus("PENDING");

            BigDecimal subtotal = BigDecimal.ZERO;
            for (CartItemTM row : cart) {
                FurnitureDTO f = cartFurniture.get(row.getFurnitureId());
                OrderItemDTO item = new OrderItemDTO(
                        f.getFurnitureId(),
                        row.getQty(),
                        BigDecimal.valueOf(row.getUnitPrice()).setScale(2, RoundingMode.HALF_UP),
                        BigDecimal.valueOf(f.getCostPrice()).setScale(2, RoundingMode.HALF_UP));
                order.getItems().add(item);
                subtotal = subtotal.add(item.getLineTotal());
            }
            order.setDiscount(subtotal.multiply(BigDecimal.valueOf(discountPercent))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));

            int orderId = orderService.placeOrder(order);

            String grandTotal = grandTotalLabel.getText();
            showAlert(Alert.AlertType.INFORMATION,
                    "Order " + formatOrderId(orderId) + " placed.\nGrand Total: LKR " + grandTotal);
            resetForm();
            loadSavedOrders();
            loadFurnitureOptions(); // stock levels changed
            lastOrderId = orderId;
            askToPrintBill(orderId);
            askToSendWhatsApp(orderId);

        } catch (IllegalArgumentException e) {
            showAlert(Alert.AlertType.WARNING, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Failed to place the order.\n" + e.getMessage());
        }
    }

    /** Print button: generate the bill of any order (defaults to the last one placed). */
    @FXML
    void printOnAction(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog(lastOrderId > 0 ? formatOrderId(lastOrderId) : "");
        dialog.setTitle("Print Bill");
        dialog.setHeaderText(null);
        dialog.setContentText("Order number (e.g. ORD-00005 or 5):");

        Optional<String> answer = dialog.showAndWait();
        if (!answer.isPresent()) {
            return;
        }
        int id = BillPrinter.parseOrderNumber(answer.get());
        if (id <= 0) {
            showAlert(Alert.AlertType.WARNING, "Please enter a valid order number.");
            return;
        }
        printBill(id);
    }

    /** WhatsApp button: send the order details of any order (selected row, else the last one placed). */
    @FXML
    void whatsappOnAction(ActionEvent event) {
        OrderDTO selected = savedTable.getSelectionModel().getSelectedItem();
        int defaultId = selected != null ? selected.getOrderId() : lastOrderId;

        TextInputDialog dialog = new TextInputDialog(defaultId > 0 ? formatOrderId(defaultId) : "");
        dialog.setTitle("Send WhatsApp");
        dialog.setHeaderText(null);
        dialog.setContentText("Order number (e.g. ORD-00005 or 5):");

        Optional<String> answer = dialog.showAndWait();
        if (!answer.isPresent()) {
            return;
        }
        int id = BillPrinter.parseOrderNumber(answer.get());
        if (id <= 0) {
            showAlert(Alert.AlertType.WARNING, "Please enter a valid order number.");
            return;
        }
        sendWhatsApp(id);
    }

    private void askToSendWhatsApp(int orderId) {
        Alert ask = new Alert(Alert.AlertType.CONFIRMATION,
                "Send the order details for " + formatOrderId(orderId) + " to the customer on WhatsApp?",
                ButtonType.YES, ButtonType.NO);
        ask.setTitle("Send WhatsApp");
        ask.setHeaderText(null);
        if (ask.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            sendWhatsApp(orderId);
        }
    }

    /** Opens WhatsApp with the order message ready to send to the customer's number. */
    private void sendWhatsApp(int orderId) {
        try {
            BillDTO bill = new BillDAO().getBill(orderId);
            if (bill == null) {
                showAlert(Alert.AlertType.WARNING, "Order " + formatOrderId(orderId) + " was not found.");
                return;
            }
            if (bill.getItems().isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Order " + bill.getOrderNo() + " has no items.");
                return;
            }

            String phone = WhatsAppOrderService.toInternationalPhone(bill.getCustomerPhone());
            if (phone == null) {
                // no usable number saved for this customer: let the cashier type one
                TextInputDialog ask = new TextInputDialog(
                        bill.getCustomerPhone() == null ? "" : bill.getCustomerPhone());
                ask.setTitle("WhatsApp Number");
                ask.setHeaderText("No valid phone number is saved for this customer.");
                ask.setContentText("WhatsApp number (e.g. 0771234567):");
                Optional<String> typed = ask.showAndWait();
                if (!typed.isPresent()) {
                    return;
                }
                phone = WhatsAppOrderService.toInternationalPhone(typed.get());
                if (phone == null) {
                    showAlert(Alert.AlertType.WARNING, "That is not a valid phone number.");
                    return;
                }
            }

            String message = WhatsAppOrderService.buildMessage(bill);
            if (!WhatsAppOrderService.open(phone, message)) {
                // this computer cannot open links: put the message on the clipboard instead
                ClipboardContent content = new ClipboardContent();
                content.putString(message);
                Clipboard.getSystemClipboard().setContent(content);
                showAlert(Alert.AlertType.INFORMATION,
                        "Could not open WhatsApp automatically.\nThe message was copied - paste it into a chat with +"
                                + phone + ".");
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Could not prepare the WhatsApp message.\n" + e.getMessage());
        }
    }

    private void askToPrintBill(int orderId) {
        Alert ask = new Alert(Alert.AlertType.CONFIRMATION,
                "Print the bill for " + formatOrderId(orderId) + " now?", ButtonType.YES, ButtonType.NO);
        ask.setTitle("Print Bill");
        ask.setHeaderText(null);
        if (ask.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            printBill(orderId);
        }
    }

    private void printBill(int orderId) {
        try {
            File pdf = BillPrinter.generate(orderId);
            BillPrinter.open(pdf);
            showAlert(Alert.AlertType.INFORMATION, "Bill saved to:\n" + pdf.getAbsolutePath());
        } catch (IllegalArgumentException e) {
            showAlert(Alert.AlertType.WARNING, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Could not generate the bill.\n" + e.getMessage());
        }
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }

    private void removeFromCart(CartItemTM item) {
        cart.remove(item);
        for (int i = 0; i < cart.size(); i++) {
            cart.get(i).setNo(i + 1);
        }
        orderTable.refresh();
        updateSummary();
    }

    private void updateSummary() {
        double subTotal = cart.stream().mapToDouble(CartItemTM::getTotal).sum();
        double discountAmount = subTotal * discountPercent / 100.0;
        double grandTotal = subTotal - discountAmount;

        subTotalLabel.setText(String.format("%,.2f", subTotal));
        discountLabel.setText(trimZero(discountPercent) + "%");
        discountAmountLabel.setText(String.format("%,.2f", discountAmount));
        grandTotalLabel.setText(String.format("%,.2f", grandTotal));
    }

    private void resetForm() {
        CartSession.clearCart();
        prepareForm();
        customerPicker.clear();
    }

    /** Fills the order number / date and the totals without touching the cart. */
    private void prepareForm() {
        orderIdField.setText(generateOrderId());
        orderDateField.setText(LocalDate.now().toString());
        clearItemInputs();
        updateSummary();
    }

    private void clearItemInputs() {
        furniturePicker.clear();
        quantityField.clear();
        unitPriceField.clear();
        furnitureField.requestFocus();
    }

    private String generateOrderId() {
        try {
            return formatOrderId(orderDAO.nextOrderId());
        } catch (SQLException e) {
            e.printStackTrace();
            return "ORD-?????";
        }
    }

    private String formatOrderId(int id) {
        return String.format("ORD-%05d", id);
    }

    private String trimZero(double value) {
        return value == (long) value ? String.valueOf((long) value) : String.valueOf(value);
    }

    private void showAlert(Alert.AlertType type, String message) {
        new Alert(type, message).show();
    }
}