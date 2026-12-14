package lk.ijse.nirman.controller;

import at.favre.lib.crypto.bcrypt.BCrypt;
import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dao.RoleDAO;
import lk.ijse.nirman.dao.UserDAO;
import lk.ijse.nirman.model.SystemUser;
import lk.ijse.nirman.util.UserRole;
import lk.ijse.nirman.util.SessionManager;
import lk.ijse.nirman.util.VideoBackground;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginController {

    @FXML
    private StackPane videoPane;

    @FXML
    private Button handleBackToMainMenu;

    @FXML
    private Button loginBtn;

    @FXML
    private Label messageLabel;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField usernameField;

    @FXML
    public void initialize() {
        VideoBackground.install(
                videoPane,
                "/lk/ijse/nirman/videos/login.mp4"
        );

        try {
            new RoleDAO().ensureRoles();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void clickLoginBtn(ActionEvent event) {

        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText(
                    "Please enter username and password."
            );
            return;
        }

        String sql =
                "SELECT password_hash FROM users WHERE username = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst =
                     connection.prepareStatement(sql)) {

            pst.setString(1, username);

            try (ResultSet rs = pst.executeQuery()) {

                if (rs.next()) {

                    String hashedPassword =
                            rs.getString("password_hash");

                    if (hashedPassword == null ||
                            hashedPassword.isEmpty()) {

                        messageLabel.setText(
                                "Invalid account password."
                        );
                        return;
                    }

                    BCrypt.Result result =
                            BCrypt.verifyer().verify(
                                    password.toCharArray(),
                                    hashedPassword
                            );

                    if (result.verified) {

                        SystemUser user =
                                new UserDAO().getUserByUsername(username);

                        if (user == null || !user.isActive()) {
                            messageLabel.setText(
                                    "This account is disabled."
                            );
                            return;
                        }

                        UserRole role =
                                UserRole.fromId(user.getRoleId());

                        if (role == null) {
                            messageLabel.setText(
                                    "This account has an unknown role."
                            );
                            return;
                        }

                        messageLabel.setText("");

                        SessionManager.setLoggedInUser(user);

                        openDashboard(role);

                    } else {
                        messageLabel.setText("Incorrect password.");
                    }

                } else {
                    messageLabel.setText("Username not found.");
                }
            }

        } catch (SQLException e) {

            e.printStackTrace();
            showAlert("Database Error", e.getMessage());

        } catch (IllegalArgumentException e) {

            e.printStackTrace();
            messageLabel.setText("Invalid password data.");
        }
    }

    /**
     * Opens the Forgot Password screen.
     */
    
    @FXML
    void clickForgotPassword(ActionEvent event) {
        try {
            System.out.println(
                getClass().getResource(
                    "/lk/ijse/nirman/view/ForgotPasswordView.fxml"
                )
            );
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/lk/ijse/nirman/view/ForgotPasswordView.fxml"
                    )
            );

            Parent forgotPasswordView = loader.load();

            loginBtn.getScene().setRoot(forgotPasswordView);

        } catch (Exception e) {
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Forgot Password Error");
            alert.setHeaderText("Unable to load ForgotPasswordView.fxml");
            alert.setContentText(
                    e.getClass().getSimpleName() + ":\n" + e.getMessage()
            );
            alert.showAndWait();
        }
    }


    /**
     * Opens the home screen that belongs to the user's role.
     */
    private void openDashboard(UserRole role) {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(role.getHomeView())
            );

            Parent dashboard = loader.load();

            loginBtn.getScene().setRoot(dashboard);

            lk.ijse.nirman.util.StartupPreferences
                    .applyAfterLogin(loginBtn.getScene());

            lk.ijse.nirman.guide.OnboardingGuide
                    .showIfFirstLogin(loginBtn.getScene());

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                    "Dashboard Loading Error",
                    "Unable to load the "
                            + role.getDisplayName()
                            + " dashboard:\n" + e.getMessage()
            );
        }
    }

    // BACK TO MAIN MENU
    @FXML
    void clickBackToMenuBtn(ActionEvent event) {

        try {

            Parent mainMenu = FXMLLoader.load(
                    getClass().getResource(
                            "/lk/ijse/nirman/view/MainMenu.fxml"
                    )
            );

            Stage stage =
                    (Stage) loginBtn.getScene().getWindow();

            stage.getScene().setRoot(mainMenu);

        } catch (IOException | NullPointerException e) {

            e.printStackTrace();

            showAlert(
                    "Navigation Error",
                    "Unable to open MainMenu.fxml"
            );
        }
    }

    private void showAlert(String title, String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
