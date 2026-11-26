package lk.ijse.nirman.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import lk.ijse.nirman.util.VideoBackground;

import java.io.IOException;
import java.net.URL;

public class MainMenuController {

    @FXML
    private StackPane root;

    @FXML
    private HBox btnRegister;

    @FXML
    private HBox btnLogin;

    @FXML
    private HBox btnDashboard;

    @FXML
    private HBox btnExit;

    @FXML
    public void initialize() {
        VideoBackground.install(root, "/lk/ijse/nirman/videos/mainmenu.mp4");
    }

    @FXML
    private void handleLogin(MouseEvent event) {
        loadPage(
                "/lk/ijse/nirman/view/LoginView.fxml",
                "Could not open the login page."
        );
    }
    

    @FXML
    private void handleRegister(MouseEvent event) {
        loadPage(
                "/lk/ijse/nirman/view/RegisterUser.fxml",
                "Could not open the registration page."
        );
    }

    private void loadPage(String fxmlPath, String errorMessage) {

        try {
            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {
                throw new IOException(
                        "FXML file not found: " + fxmlPath
                );
            }

            FXMLLoader loader = new FXMLLoader(resource);
            Parent page = loader.load();

            if (root == null || root.getScene() == null) {
                throw new IllegalStateException(
                        "Main menu root or scene is not available."
                );
            }

            root.getScene().setRoot(page);

        } catch (Exception e) {
            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    errorMessage + "\n" + e.getMessage()
            ).show();
        }
    }

    @FXML
    private void handleExit(MouseEvent event) {
        Platform.exit();
    }
}