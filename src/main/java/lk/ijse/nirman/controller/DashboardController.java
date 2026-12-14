package lk.ijse.nirman.controller;

import java.text.DecimalFormat;
import java.util.List;
import java.util.Map;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;

import lk.ijse.nirman.dao.CustomerDAO;
import lk.ijse.nirman.dao.DashboardDAO;
import lk.ijse.nirman.dao.OrderDAO;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SessionManager;

/**
 * Admin dashboard: summary cards, monthly sales bar chart, top-categories pie chart
 * and recent activity. Page navigation is handled by the shared Sidebar.
 */
public class DashboardController {

    // header
    @FXML private Label welcomeLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;

    // summary cards
    @FXML private Label totalProductsLabel;
    @FXML private Label totalCustomersLabel;
    @FXML private Label totalOrdersLabel;
    @FXML private Label totalRevenueLabel;

    // charts / lists
    @FXML private BarChart<String, Number> salesChart;
    @FXML private ComboBox<String> salesRangeCombo;
    @FXML private PieChart categoryChart;
    @FXML private ListView<String> activityList;

    private static final String RANGE_6 = "Last 6 months";
    private static final String RANGE_12 = "Last 12 months";
    private static final String BAR_COLOR = "-fx-bar-fill: #704321;";
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0");
    private static final DecimalFormat MONEY_2 = new DecimalFormat("#,##0.00");

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final DashboardDAO dashboardDAO = new DashboardDAO();

    @FXML
    public void initialize() {
        showLoggedInUser();

        salesRangeCombo.setItems(FXCollections.observableArrayList(RANGE_6, RANGE_12));
        salesRangeCombo.getSelectionModel().selectFirst();
        salesRangeCombo.valueProperty().addListener((obs, old, now) -> loadSalesChart());

        activityList.setPlaceholder(new Label("No recent activity"));
        categoryChart.setTitle(null);

        refresh();
    }

    /** Reloads every figure on the page. Each part is independent, so one failing query never blanks the rest. */
    public void refresh() {
        loadSummaryCards();
        loadSalesChart();
        loadCategoryChart();
        loadActivities();
    }

    // ================= HEADER =================

    private void showLoggedInUser() {
        String username = SessionManager.getCurrentUsername();
        usernameLabel.setText(username == null ? "Guest" : username);
        roleLabel.setText(lk.ijse.nirman.util.UserRole.currentDisplayName());
    }

    // ================= SUMMARY CARDS =================

    private void loadSummaryCards() {
        try {
            totalProductsLabel.setText(String.valueOf(dashboardDAO.getProductCount()));
        } catch (Exception e) {
            e.printStackTrace();
            totalProductsLabel.setText("0");
        }

        try {
            totalCustomersLabel.setText(String.valueOf(customerDAO.getCustomerCount()));
        } catch (Exception e) {
            e.printStackTrace();
            totalCustomersLabel.setText("0");
        }

        try {
            totalOrdersLabel.setText(String.valueOf(orderDAO.countOrders()));
            totalRevenueLabel.setText("Rs. " + MONEY.format(orderDAO.getTotalRevenue()));
        } catch (Exception e) {
            e.printStackTrace();
            totalOrdersLabel.setText("0");
            totalRevenueLabel.setText("Rs. 0");
        }

        try {
            int low = dashboardDAO.getLowStockCount();
            descriptionLabel.setText(low == 0
                    ? "Manage your business with ease and efficiency"
                    : low + " item(s) need restocking - check Inventory");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ================= BAR CHART: SALES PER MONTH =================

    private void loadSalesChart() {
        if (salesChart == null) {
            return;
        }
        int months = RANGE_12.equals(salesRangeCombo.getValue()) ? 12 : 6;

        try {
            Map<String, Double> monthly = orderDAO.getMonthlySales(months);

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Net sales");

            for (Map.Entry<String, Double> e : monthly.entrySet()) {
                final String month = e.getKey();
                final double value = e.getValue();

                XYChart.Data<String, Number> point = new XYChart.Data<>(month, value);
                // the bar node is created later by the chart, so style it when it appears
                point.nodeProperty().addListener((obs, old, node) -> {
                    if (node != null) {
                        node.setStyle(BAR_COLOR);
                        Tooltip.install(node, new Tooltip(month + ": Rs. " + MONEY_2.format(value)));
                    }
                });
                series.getData().add(point);
            }

            salesChart.getData().clear();
            salesChart.getData().add(series);

        } catch (Exception e) {
            e.printStackTrace();
            salesChart.getData().clear();
        }
    }

    // ================= PIE CHART: TOP CATEGORIES =================

    private void loadCategoryChart() {
        try {
            Map<String, Double> sales = dashboardDAO.getCategorySales(5);

            double total = 0;
            for (double v : sales.values()) {
                total += v;
            }

            categoryChart.getData().clear();
            for (Map.Entry<String, Double> e : sales.entrySet()) {
                PieChart.Data slice = new PieChart.Data(e.getKey(), e.getValue());
                categoryChart.getData().add(slice);

                final double percent = total == 0 ? 0 : e.getValue() * 100 / total;
                final String text = e.getKey() + ": Rs. " + MONEY.format(e.getValue())
                        + " (" + Math.round(percent) + "%)";
                slice.nodeProperty().addListener((obs, old, node) -> {
                    if (node != null) {
                        Tooltip.install(node, new Tooltip(text));
                    }
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
            categoryChart.getData().clear();
        }
    }

    // ================= RECENT ACTIVITY =================

    private void loadActivities() {
        try {
            List<String> lines = dashboardDAO.getRecentActivities(10);
            activityList.setItems(FXCollections.observableArrayList(lines));
        } catch (Exception e) {
            e.printStackTrace();
            activityList.getItems().clear();
        }
    }

    // ================= ACTIONS =================

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }
}
