package lk.ijse.nirman.util;

import java.util.List;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import lk.ijse.nirman.dao.SettingDAO;
import lk.ijse.nirman.dto.UserSettingsDTO;

/** Applies the signed-in user's saved preferences right after login. */
public final class StartupPreferences {

    private static final int MAX_LINES = 10;

    private StartupPreferences() {
    }

    /** Never throws: a settings problem must not stop the user from using the system. */
    public static void applyAfterLogin(Scene scene) {
        try {
            int userId = SessionManager.getCurrentUserId();
            if (userId <= 0) {
                return;
            }
            UserSettingsDTO settings = new SettingDAO().get(userId);
            ThemeManager.apply(scene, settings.getTheme());

            UserRole role = UserRole.current();
            boolean seesStock = role == UserRole.ADMIN || role == UserRole.INVENTORY;

            if (settings.isNotificationsEnabled() && seesStock) {
                // show after the dashboard is on screen
                Platform.runLater(() -> showLowStockAlert(false));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Pops up the list of items that are at or below their reorder level.
     * When there is nothing to report the popup is only shown if {@code tellWhenEmpty} is true.
     */
    public static void showLowStockAlert(boolean tellWhenEmpty) {
        try {
            List<String> lines = new SettingDAO().getLowStockLines();
            if (lines.isEmpty()) {
                if (tellWhenEmpty) {
                    show(Alert.AlertType.INFORMATION, "Stock Check", "All items are above their reorder level.");
                }
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(lines.size(), MAX_LINES); i++) {
                sb.append("- ").append(lines.get(i)).append('\n');
            }
            if (lines.size() > MAX_LINES) {
                sb.append("...and ").append(lines.size() - MAX_LINES).append(" more.");
            }
            show(Alert.AlertType.WARNING, "Low Stock Alert",
                    lines.size() + " item(s) need restocking:\n\n" + sb);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show(); // non-blocking so it never holds up the dashboard
    }
}
