package lk.ijse.nirman.controller;

import java.io.IOException;
import java.net.URL;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;

import lk.ijse.nirman.util.UserRole;
import lk.ijse.nirman.util.UserRole.Page;

/**
 * Shared sidebar. It only shows the pages the signed-in role may open, and it refuses to open
 * a page the role is not allowed to see even if a button were triggered some other way.
 */
public class SidebarController {

    private static final String VIEW_PATH =
            "/lk/ijse/nirman/view/";

    @FXML private Button homeMenu;
    @FXML private Button categoryBtn;
    @FXML private Button supplierBtn;
    @FXML private Button furnitureBtn;
    @FXML private Button customerBtn;
    @FXML private Button purchaseBtn;
    @FXML private Button orderBtn;
    @FXML private Button paymentBtn;
    @FXML private Button inventoryBtn;
    @FXML private Button reportBtn;
    @FXML private Button deliveryBtn;
    @FXML private Button expensesBtn;
    @FXML private Button settingsBtn;
    @FXML private Button profileBtn;

    @FXML
    public void initialize() {
        UserRole role = UserRole.current();

        show(homeMenu, role, Page.HOME);
        show(categoryBtn, role, Page.CATEGORY);
        show(supplierBtn, role, Page.SUPPLIER);
        show(furnitureBtn, role, Page.FURNITURE);
        show(customerBtn, role, Page.CUSTOMER);
        show(purchaseBtn, role, Page.PURCHASE);
        show(orderBtn, role, Page.ORDER);
        show(paymentBtn, role, Page.PAYMENT);
        show(inventoryBtn, role, Page.INVENTORY);
        show(reportBtn, role, Page.REPORT);
        show(deliveryBtn, role, Page.DELIVERY);
        show(expensesBtn, role, Page.EXPENSES);
        show(settingsBtn, role, Page.SETTINGS);
        show(profileBtn, role, Page.PROFILE);
    }

    /** Hidden buttons also give up their space, so there are no gaps in the menu. An unknown role sees nothing. */
    private void show(Button button, UserRole role, Page page) {
        if (button == null) {
            return;
        }
        boolean allowed = role != null && role.canOpen(page);
        button.setVisible(allowed);
        button.setManaged(allowed);
    }

    // Dashboard: every role has its own home screen
    @FXML
    private void handleDashboardHome(ActionEvent event) {
        UserRole role = UserRole.current();
        String file = role == null ? "Dashboard.fxml" : role.getHomeView().substring(VIEW_PATH.length());
        navigateToPage(event, file, "Dashboard", Page.HOME);
    }

    @FXML
    private void handleCategory(ActionEvent event) {
        navigateToPage(event, "Category.fxml", "Category", Page.CATEGORY);
    }

    @FXML
    private void handleSupplier(ActionEvent event) {
        navigateToPage(event, "Supplier.fxml", "Supplier", Page.SUPPLIER);
    }

    @FXML
    private void handleFurniture(ActionEvent event) {
        navigateToPage(event, "Furniture.fxml", "Furniture", Page.FURNITURE);
    }

    @FXML
    private void handleCustomer(ActionEvent event) {
        navigateToPage(event, "Customer.fxml", "Customer", Page.CUSTOMER);
    }

    @FXML
    private void handlePurchase(ActionEvent event) {
        navigateToPage(event, "Purchase.fxml", "Purchase", Page.PURCHASE);
    }

    @FXML
    private void handleOrder(ActionEvent event) {
        navigateToPage(event, "Order.fxml", "Order", Page.ORDER);
    }

    @FXML
    private void handlePayment(ActionEvent event) {
        navigateToPage(event, "Payment.fxml", "Payment", Page.PAYMENT);
    }

    @FXML
    private void handleInventory(ActionEvent event) {
        navigateToPage(event, "Inventory.fxml", "Inventory", Page.INVENTORY);
    }

    @FXML
    private void handleReport(ActionEvent event) {
        navigateToPage(event, "Report.fxml", "Report", Page.REPORT);
    }

    @FXML
    private void handleDelivery(ActionEvent event) {
        navigateToPage(event, "Delivery.fxml", "Delivery", Page.DELIVERY);
    }

    @FXML
    private void handleExpenses(ActionEvent event) {
        navigateToPage(event, "Expenses.fxml", "Expenses", Page.EXPENSES);
    }

    @FXML
    private void handleSettings(ActionEvent event) {
        navigateToPage(event, "Setting.fxml", "Settings", Page.SETTINGS);
    }

    @FXML
    private void handleProfile(ActionEvent event) {
        navigateToPage(event, "Profile.fxml", "Profile", Page.PROFILE);
    }

    // Reusable navigation method
    private void navigateToPage(
            ActionEvent event,
            String fxmlFile,
            String pageName,
            Page page) {

        UserRole role = UserRole.current();
        if (role == null || !role.canOpen(page)) {
            Alert denied = new Alert(Alert.AlertType.WARNING);
            denied.setTitle("Access Denied");
            denied.setHeaderText(null);
            denied.setContentText("Your role does not have access to " + pageName + ".");
            denied.showAndWait();
            return;
        }

        try {
            String path = VIEW_PATH + fxmlFile;

            URL resource = getClass().getResource(path);

            if (resource == null) {
                throw new IOException(
                        "FXML file not found: " + path
                );
            }

            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();

            Node source = (Node) event.getSource();

            if (source.getScene() == null) {
                throw new IOException(
                        "Current scene is not available."
                );
            }

            source.getScene().setRoot(root);

            System.out.println(
                    pageName + " page loaded successfully!"
            );

        } catch (Exception e) {

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText("Cannot Open " + pageName);
            alert.setContentText(
                    e.getClass().getSimpleName()
                    + ": " + e.getMessage()
            );
            alert.showAndWait();
        }
    }
}
