package lk.ijse.nirman.util;

import java.io.IOException;
import java.net.URL;
import java.util.Optional;

import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import lk.ijse.nirman.dto.UserSettingsDTO;

/**
 * Shared navigation helpers so every page logs out and switches views the
 * same way (swapping the scene root keeps the window size/maximized state).
 */
public final class NavigationUtil {

    public static final String VIEW_PATH = "/lk/ijse/nirman/view/";
    public static final String MAIN_MENU = VIEW_PATH + "MainMenu.fxml";

    private NavigationUtil() {
    }

    /** Replace the root of the scene that owns the event source. */
    public static void navigate(ActionEvent event, String fxmlPath, String pageName) {
        try {
            URL resource = NavigationUtil.class.getResource(fxmlPath);
            if (resource == null) {
                throw new IOException("FXML file not found: " + fxmlPath);
            }

            Scene scene = ((Node) event.getSource()).getScene();
            if (scene == null) {
                throw new IOException("Current scene is not available.");
            }

            Parent root = FXMLLoader.load(resource);
            scene.setRoot(root);

        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText("Cannot open " + pageName);
            alert.setContentText(e.getClass().getSimpleName() + ": " + e.getMessage());
            alert.showAndWait();
        }
    }

    /** Ask for confirmation, clear the session and go back to the main menu. */
    public static void logout(ActionEvent event) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to log out?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Logout");
        confirm.setHeaderText(null);

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.YES) {
            SessionManager.logout();
            ThemeManager.apply(((Node) event.getSource()).getScene(), UserSettingsDTO.LIGHT);
            navigate(event, MAIN_MENU, "Main Menu");
        }
    }
}