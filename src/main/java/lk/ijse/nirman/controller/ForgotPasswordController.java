package lk.ijse.nirman.controller;

import jakarta.mail.MessagingException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import lk.ijse.nirman.services.PasswordResetService;

import java.io.IOException;
import java.sql.SQLException;

public class ForgotPasswordController {

    private final PasswordResetService resetService =
            new PasswordResetService();

    private String currentUsername;

    @FXML private VBox requestPane;
    @FXML private VBox otpPane;
    @FXML private VBox resetPane;

    @FXML private TextField usernameField;
    @FXML private TextField otpField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML private Label messageLabel;

    @FXML
    public void initialize() {
        showRequestPane();
    }

    // Stage 1: Request OTP
    @FXML
    void handleSendCode(ActionEvent event) {

        String username = usernameField.getText().trim();

        if (username.isEmpty()) {
            showMessage("Please enter your username.");
            return;
        }

        try {
            resetService.sendOtp(username);

            currentUsername = username;

            showOtpPane();
            showMessage("Verification code sent to the administrator email.");

        } catch (IllegalArgumentException e) {
            showMessage("Unable to process this recovery request.");
            
        } catch (IllegalStateException e) {
            e.printStackTrace();
            showMessage("Email configuration error: " + e.getMessage());

        } catch (MessagingException e) {
            e.printStackTrace();
            showMessage("Unable to send verification email. Check email configuration.");

        } catch (SQLException e) {
            e.printStackTrace();
            showMessage("Database connection error.");
        }
    }

    // Stage 2: Verify OTP
    @FXML
    void handleVerifyCode(ActionEvent event) {

        String otp = otpField.getText().trim();

        if (!otp.matches("\\d{6}")) {
            showMessage("Enter a valid 6-digit verification code.");
            return;
        }

        boolean verified = resetService.verifyOtp(
                currentUsername,
                otp
        );

        if (verified) {
            showResetPane();
            showMessage("Verification successful. Set your new password.");
        } else {
            showMessage("Invalid or expired verification code.");
        }
    }

    // Stage 3: Reset password
    @FXML
    void handleResetPassword(ActionEvent event) {

        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (newPassword.isBlank() || confirmPassword.isBlank()) {
            showMessage("Please complete both password fields.");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            showMessage("Passwords do not match.");
            return;
        }

        try {
            boolean success = resetService.resetPassword(
                    currentUsername,
                    newPassword
            );

            if (success) {
                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Password Reset",
                        "Your password has been successfully updated."
                );

                returnToLogin();

            } else {
                showMessage("Password reset failed. Request a new code.");
            }

        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
            showMessage("Database error while updating password.");
        }
    }

    // Navigation between stages
    private void showRequestPane() {
        requestPane.setVisible(true);
        requestPane.setManaged(true);

        otpPane.setVisible(false);
        otpPane.setManaged(false);

        resetPane.setVisible(false);
        resetPane.setManaged(false);
    }

    private void showOtpPane() {
        requestPane.setVisible(false);
        requestPane.setManaged(false);

        otpPane.setVisible(true);
        otpPane.setManaged(true);

        resetPane.setVisible(false);
        resetPane.setManaged(false);
    }

    private void showResetPane() {
        requestPane.setVisible(false);
        requestPane.setManaged(false);

        otpPane.setVisible(false);
        otpPane.setManaged(false);

        resetPane.setVisible(true);
        resetPane.setManaged(true);
    }

    private void showMessage(String message) {
        messageLabel.setText(message);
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

    @FXML
    void handleBackToLogin(ActionEvent event) {
        returnToLogin();
    }

    private void returnToLogin() {
        try {
            Parent loginView = FXMLLoader.load(
                    getClass().getResource(
                            "/lk/ijse/nirman/view/LoginView.fxml"
                    )
            );

            requestPane.getScene().setRoot(loginView);

        } catch (IOException e) {
            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Navigation Error",
                    "Unable to return to login page."
            );
        }
    }
}
