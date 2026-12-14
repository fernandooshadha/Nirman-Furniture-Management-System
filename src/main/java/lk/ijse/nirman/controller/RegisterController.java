package lk.ijse.nirman.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

import lk.ijse.nirman.dao.RoleDAO;
import lk.ijse.nirman.services.UserService;
import lk.ijse.nirman.util.UserRole;
import lk.ijse.nirman.util.ValidationUtil;
import lk.ijse.nirman.util.VideoBackground;

import java.io.IOException;
import java.sql.SQLException;

public class RegisterController {

    @FXML
    private StackPane rootPane;

    @FXML
    private TextField usernameField;

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField emailField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private ComboBox<String> roleComboBox;

    private final UserService userService = new UserService();

    @FXML
    public void initialize() {

        VideoBackground.install(rootPane, "/lk/ijse/nirman/videos/registerr.mp4");

        roleComboBox.getItems().clear();

        for (UserRole role : UserRole.values()) {
            roleComboBox.getItems().add(role.getRegisterName());
        }

        roleComboBox.setValue(UserRole.CASHIER.getRegisterName());

        // users.role_id is a foreign key, so every role must exist in the roles table
        try {
            new RoleDAO().ensureRoles();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleRegister() {

        String username = usernameField.getText().trim();
        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String selectedRole = roleComboBox.getValue();

        try {

            if (!ValidationUtil.isNotEmpty(username)
                    || !ValidationUtil.isNotEmpty(fullName)
                    || !ValidationUtil.isNotEmpty(password)
                    || selectedRole == null) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Missing Information",
                        "Please fill in all required fields."
                );
                return;
            }

            if (!ValidationUtil.isValidUsername(username)) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Invalid Username",
                        "Username must contain 4-20 characters.\n"
                        + "Only letters, numbers and underscores are allowed."
                );
                return;
            }

            if (!ValidationUtil.isValidName(fullName)) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Invalid Name",
                        "Please enter a valid full name."
                );
                return;
            }

            if (ValidationUtil.isNotEmpty(email)
                    && !ValidationUtil.isValidEmail(email)) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Invalid Email",
                        "Please enter a valid email address."
                );
                return;
            }

            if (!ValidationUtil.isValidPassword(password)) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Weak Password",
                        "Password must contain at least 8 characters."
                );
                return;
            }

            UserRole role = UserRole.fromRegisterName(selectedRole);

            if (role == null) {
                showAlert(
                        Alert.AlertType.WARNING,
                        "Invalid Role",
                        "Please select a valid user role."
                );
                return;
            }

            int roleId = role.getRoleId();

            boolean registered = userService.registerUser(
                    username,
                    password,
                    fullName,
                    roleId
            );

            if (registered) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Registration Successful",
                        "New " + role.getDisplayName() + " registered successfully!"
                );

                clearFields();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Registration Failed",
                        "Unable to register the user."
                );
            }

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Validation Error",
                    e.getMessage()
            );

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    "Something went wrong while saving user details."
            );
        }
    }

    @FXML
    private void handleClear() {
        clearFields();
    }

    private void clearFields() {

        usernameField.clear();
        fullNameField.clear();
        emailField.clear();
        passwordField.clear();

        roleComboBox.setValue(UserRole.CASHIER.getRegisterName());
    }

    @FXML
    private void handleBackToLogin() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/lk/ijse/nirman/view/LoginView.fxml"
                    )
            );

            Parent loginView = loader.load();

            rootPane.getScene().setRoot(loginView);

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Navigation Error",
                    "Could not open the login page."
            );
        }
    }

    private void showAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}