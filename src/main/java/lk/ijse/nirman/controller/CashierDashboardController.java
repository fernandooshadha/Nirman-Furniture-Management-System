package lk.ijse.nirman.controller;

import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;

import lk.ijse.nirman.dao.OrderDAO;
import lk.ijse.nirman.dao.RoleDashboardDAO;
import lk.ijse.nirman.dto.OrderDTO;
import lk.ijse.nirman.util.DashboardHeader;
import lk.ijse.nirman.util.NavigationUtil;

/** Home screen for the Cashier role: today's sales, pending orders and quick links to the cashier pages. */
public class CashierDashboardController {

    @FXML private Label welcomeLabel;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;

    @FXML private Label todayOrdersLabel;
    @FXML private Label todaySalesLabel;
    @FXML private Label pendingOrdersLabel;
    @FXML private Label outstandingLabel;

    @FXML private BarChart<String, Number> salesChart;

    @FXML private TableView<OrderDTO> recentOrdersTable;
    @FXML private TableColumn<OrderDTO, String> orderIdColumn;
    @FXML private TableColumn<OrderDTO, String> customerColumn;
    @FXML private TableColumn<OrderDTO, String> amountColumn;
    @FXML private TableColumn<OrderDTO, String> statusColumn;
    @FXML private TableColumn<OrderDTO, String> dateColumn;

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0");
    private static final DecimalFormat MONEY_2 = new DecimalFormat("#,##0.00");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final OrderDAO orderDAO = new OrderDAO();
    private final RoleDashboardDAO dashboardDAO = new RoleDashboardDAO();

    @FXML
    public void initialize() {
        DashboardHeader.fill(welcomeLabel, usernameLabel, roleLabel);

        orderIdColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOrderCode()));
        customerColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCustomerName() == null ? "-" : c.getValue().getCustomerName()));
        amountColumn.setCellValueFactory(c -> new SimpleStringProperty(
                MONEY_2.format(c.getValue().getTotalAmount())));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getOrderDate() == null ? "" : c.getValue().getOrderDate().format(DATE)));
        recentOrdersTable.setPlaceholder(new Label("No orders yet"));

        refresh();
    }

    /** Every part is loaded on its own, so one failing query never blanks the rest of the page. */
    private void refresh() {
        try {
            todayOrdersLabel.setText(String.valueOf(dashboardDAO.countTodayOrders()));
            todaySalesLabel.setText("Rs. " + MONEY.format(orderDAO.getTodaySales()));
        } catch (Exception e) {
            e.printStackTrace();
            todayOrdersLabel.setText("0");
            todaySalesLabel.setText("Rs. 0");
        }

        try {
            pendingOrdersLabel.setText(String.valueOf(dashboardDAO.countPendingOrders()));
        } catch (Exception e) {
            e.printStackTrace();
            pendingOrdersLabel.setText("0");
        }

        try {
            outstandingLabel.setText("Rs. " + MONEY.format(dashboardDAO.getOutstandingBalance()));
        } catch (Exception e) {
            e.printStackTrace();
            outstandingLabel.setText("Rs. 0");
        }

        loadSalesChart();

        try {
            List<OrderDTO> recent = orderDAO.getRecentOrders(10);
            recentOrdersTable.setItems(FXCollections.observableArrayList(recent));
        } catch (Exception e) {
            e.printStackTrace();
            recentOrdersTable.getItems().clear();
        }
    }

    private void loadSalesChart() {
        try {
            Map<String, Double> monthly = orderDAO.getMonthlySales(6);

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (Map.Entry<String, Double> e : monthly.entrySet()) {
                final String month = e.getKey();
                final double value = e.getValue();
                XYChart.Data<String, Number> point = new XYChart.Data<>(month, value);
                point.nodeProperty().addListener((obs, old, node) -> {
                    if (node != null) {
                        node.setStyle("-fx-bar-fill: #704321;");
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

    // ---------------------------------------------------------------- actions

    @FXML
    void openOrders(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Order.fxml", "Orders");
    }

    @FXML
    void openCustomers(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Customer.fxml", "Customers");
    }

    @FXML
    void openPayments(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Payment.fxml", "Payments");
    }

    @FXML
    void openReports(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Report.fxml", "Reports");
    }

    @FXML
    void clickLogoutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }
}
