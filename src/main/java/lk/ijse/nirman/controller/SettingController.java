package lk.ijse.nirman.controller;

import java.sql.SQLException;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import lk.ijse.nirman.dao.SettingDAO;
import lk.ijse.nirman.dto.UserSettingsDTO;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SessionManager;
import lk.ijse.nirman.util.StartupPreferences;
import lk.ijse.nirman.util.ThemeManager;

public class SettingController {

    // ---------------- banner ----------------
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;

    // ---------------- preferences ----------------
    @FXML private ComboBox<String> themeCombo;
    @FXML private CheckBox notifyCheck;
    @FXML private CheckBox emailCheck;
    @FXML private Label statusLabel;

    private final SettingDAO settingDAO = new SettingDAO();

    @FXML
    public void initialize() {
        String username = SessionManager.getCurrentUsername();
        usernameLabel.setText(username == null ? "Guest" : username);
        roleLabel.setText(lk.ijse.nirman.util.UserRole.currentDisplayName());

        themeCombo.setItems(FXCollections.observableArrayList(UserSettingsDTO.LIGHT, UserSettingsDTO.DARK));
        loadSettings();
    }

    @FXML
    void handleSave(ActionEvent event) {
        int userId = SessionManager.getCurrentUserId();
        if (userId <= 0) {
            showAlert(Alert.AlertType.WARNING, "Not Signed In", "Sign in again to save your preferences.");
            return;
        }
        if (themeCombo.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Please choose a theme.");
            return;
        }

        UserSettingsDTO settings = new UserSettingsDTO(
                themeCombo.getValue(), notifyCheck.isSelected(), emailCheck.isSelected());
        try {
            if (settingDAO.save(userId, settings)) {
                ThemeManager.apply(themeCombo.getScene(), settings.getTheme()); // takes effect straight away
                statusLabel.setText("Preferences saved.");
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Your preferences could not be saved.");
            }
        } catch (SQLException e) {
            handleDbError(e);
        }
    }

    /** Puts the form back to what is stored in the database (does not change anything saved). */
    @FXML
    void handleReset(ActionEvent event) {
        loadSettings();
        statusLabel.setText("Showing your saved preferences.");
    }

    @FXML
    void handleCheckStock(ActionEvent event) {
        StartupPreferences.showLowStockAlert(true);
    }

    /** Opens the assistant's tour again on request (it never reopens by itself after the first login). */
    @FXML
    void handleReplayGuide(ActionEvent event) {
        lk.ijse.nirman.guide.OnboardingGuide.replay(themeCombo.getScene());
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }

    // ---------------- helpers ----------------

    private void loadSettings() {
        UserSettingsDTO settings = new UserSettingsDTO();
        int userId = SessionManager.getCurrentUserId();
        if (userId > 0) {
            try {
                settings = settingDAO.get(userId);
            } catch (SQLException e) {
                handleDbError(e);
            }
        }
        themeCombo.setValue(settings.getTheme());
        notifyCheck.setSelected(settings.isNotificationsEnabled());
        emailCheck.setSelected(settings.isEmailNotifications());
        statusLabel.setText("");
    }

    private void handleDbError(SQLException e) {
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
