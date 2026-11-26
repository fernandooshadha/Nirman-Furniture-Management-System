package lk.ijse.nirman.controller;

import java.util.List;
import java.util.Map;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;

import lk.ijse.nirman.dao.RoleDashboardDAO;
import lk.ijse.nirman.dao.SettingDAO;
import lk.ijse.nirman.util.DashboardHeader;
import lk.ijse.nirman.util.NavigationUtil;

/** Home screen for the Inventory Manager role: stock health, suppliers and recent purchases. */
public class InventoryDashboardController {

    @FXML private Label welcomeLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;

    @FXML private Label totalProductsLabel;
    @FXML private Label lowStockLabel;
    @FXML private Label outOfStockLabel;
    @FXML private Label suppliersLabel;

    @FXML private BarChart<String, Number> stockChart;
    @FXML private ListView<String> lowStockList;
    @FXML private ListView<String> purchaseList;

    private final RoleDashboardDAO dashboardDAO = new RoleDashboardDAO();

    @FXML
    public void initialize() {
        DashboardHeader.fill(welcomeLabel, usernameLabel, roleLabel);

        lowStockList.setPlaceholder(new Label("All items are above their reorder level"));
        purchaseList.setPlaceholder(new Label("No purchases recorded yet"));

        refresh();
    }

    private void refresh() {
        try {
            totalProductsLabel.setText(String.valueOf(dashboardDAO.countProducts()));
            lowStockLabel.setText(String.valueOf(dashboardDAO.countLowStock()));
            outOfStockLabel.setText(String.valueOf(dashboardDAO.countOutOfStock()));
        } catch (Exception e) {
            e.printStackTrace();
            totalProductsLabel.setText("0");
            lowStockLabel.setText("0");
            outOfStockLabel.setText("0");
        }

        try {
            suppliersLabel.setText(String.valueOf(dashboardDAO.countSuppliers()));
        } catch (Exception e) {
            e.printStackTrace();
            suppliersLabel.setText("0");
        }

        try {
            Map<String, Integer> stock = dashboardDAO.getStockByCategory(8);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (Map.Entry<String, Integer> e : stock.entrySet()) {
                final String category = e.getKey();
                final int qty = e.getValue();
                XYChart.Data<String, Number> point = new XYChart.Data<>(category, qty);
                point.nodeProperty().addListener((obs, old, node) -> {
                    if (node != null) {
                        node.setStyle("-fx-bar-fill: #704321;");
                        Tooltip.install(node, new Tooltip(category + ": " + qty + " unit(s)"));
                    }
                });
                series.getData().add(point);
            }
            stockChart.getData().clear();
            stockChart.getData().add(series);
        } catch (Exception e) {
            e.printStackTrace();
            stockChart.getData().clear();
        }

        try {
            List<String> lines = new SettingDAO().getLowStockLines();
            lowStockList.setItems(FXCollections.observableArrayList(lines));
        } catch (Exception e) {
            e.printStackTrace();
            lowStockList.getItems().clear();
        }

        try {
            purchaseList.setItems(FXCollections.observableArrayList(dashboardDAO.getRecentPurchases(8)));
        } catch (Exception e) {
            e.printStackTrace();
            purchaseList.getItems().clear();
        }
    }

    // ---------------------------------------------------------------- actions

    @FXML
    void openFurniture(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Furniture.fxml", "Furniture");
    }

    @FXML
    void openPurchases(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Purchase.fxml", "Purchase");
    }

    @FXML
    void openInventory(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Inventory.fxml", "Inventory");
    }

    @FXML
    void openSuppliers(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Supplier.fxml", "Supplier");
    }

    @FXML
    void openExpenses(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Expenses.fxml", "Expenses");
    }

    @FXML
    void clickLogoutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }
}
