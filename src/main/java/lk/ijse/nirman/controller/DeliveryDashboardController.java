package lk.ijse.nirman.controller;

import java.util.Map;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;

import lk.ijse.nirman.dao.DeliveryDAO;
import lk.ijse.nirman.dao.RoleDashboardDAO;
import lk.ijse.nirman.util.DashboardHeader;
import lk.ijse.nirman.util.NavigationUtil;

/** Home screen for the Delivery Coordinator role: what is due, on the road and done. */
public class DeliveryDashboardController {

    @FXML private Label welcomeLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;

    @FXML private Label dueTodayLabel;
    @FXML private Label scheduledLabel;
    @FXML private Label inTransitLabel;
    @FXML private Label deliveredLabel;
    @FXML private Label awaitingLabel;

    @FXML private ListView<String> upcomingList;
    @FXML private PieChart statusChart;

    private final RoleDashboardDAO dashboardDAO = new RoleDashboardDAO();

    @FXML
    public void initialize() {
        DashboardHeader.fill(welcomeLabel, usernameLabel, roleLabel);

        upcomingList.setPlaceholder(new Label("No scheduled or in-transit deliveries"));
        statusChart.setTitle(null);

        refresh();
    }

    private void refresh() {
        try {
            Map<String, Integer> counts = dashboardDAO.getDeliveryCounts();
            scheduledLabel.setText(String.valueOf(counts.get(DeliveryDAO.SCHEDULED)));
            inTransitLabel.setText(String.valueOf(counts.get(DeliveryDAO.IN_TRANSIT)));
            deliveredLabel.setText(String.valueOf(counts.get(DeliveryDAO.DELIVERED)));

            statusChart.getData().clear();
            for (Map.Entry<String, Integer> e : counts.entrySet()) {
                if (e.getValue() > 0) {
                    PieChart.Data slice = new PieChart.Data(e.getKey() + " (" + e.getValue() + ")", e.getValue());
                    statusChart.getData().add(slice);
                    final String tip = e.getKey() + ": " + e.getValue();
                    slice.nodeProperty().addListener((obs, old, node) -> {
                        if (node != null) {
                            Tooltip.install(node, new Tooltip(tip));
                        }
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            scheduledLabel.setText("0");
            inTransitLabel.setText("0");
            deliveredLabel.setText("0");
            statusChart.getData().clear();
        }

        try {
            dueTodayLabel.setText(String.valueOf(dashboardDAO.countDeliveriesDueToday()));
        } catch (Exception e) {
            e.printStackTrace();
            dueTodayLabel.setText("0");
        }

        try {
            upcomingList.setItems(FXCollections.observableArrayList(dashboardDAO.getUpcomingDeliveries(15)));
        } catch (Exception e) {
            e.printStackTrace();
            upcomingList.getItems().clear();
        }

        try {
            int waiting = dashboardDAO.countOrdersWithoutDelivery();
            awaitingLabel.setText(waiting + " order(s) have no delivery arranged yet");
        } catch (Exception e) {
            e.printStackTrace();
            awaitingLabel.setText("");
        }
    }

    // ---------------------------------------------------------------- actions

    @FXML
    void openDeliveries(ActionEvent event) {
        NavigationUtil.navigate(event, NavigationUtil.VIEW_PATH + "Delivery.fxml", "Delivery");
    }

    @FXML
    void clickLogoutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }
}
