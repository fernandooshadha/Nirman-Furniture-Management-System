package lk.ijse.nirman.controller;

import at.favre.lib.crypto.bcrypt.BCrypt;
import lk.ijse.nirman.dao.ProfileDAO;
import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SessionManager;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;

import lk.ijse.nirman.dto.ProfileDTO;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ProfileController {

    @FXML private Label descriptionLabel;
    @FXML private Label joinedDateLabel;
    @FXML private Label profileEmailLabel;
    @FXML private Label profileImageLabel;
    @FXML private Label profileNameLabel;
    @FXML private Label profileRoleLabel;
    @FXML private Label profileUsernameLabel;
    @FXML private Label roleLabel;
    @FXML private Label usernameLabel;
    @FXML private Label welcomeLabel;

    @FXML private TextField fullNameField;
    @FXML private TextField roleField;
    @FXML private TextField usernameField;

    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML private Button changePhotoBtn;
    @FXML private Button resetBtn;
    @FXML private Button saveChangesBtn;
    @FXML private Button topLogoutBtn;

    private final ProfileDAO profileDAO = new ProfileDAO();

    private int currentUserId;
    private String selectedImagePath;

    @FXML
    public void initialize() {
        currentUserId = SessionManager.getUserId();
        loadProfile();
    }

    // Load current user's profile
    private void loadProfile() {

        String sql =
                "SELECT u.user_id, u.username, u.full_name, u.role_id, " +
                "p.email, p.profile_picture " +
                "FROM users u " +
                "LEFT JOIN user_profiles p ON u.user_id = p.user_id " +
                "WHERE u.user_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, currentUserId);

            try (ResultSet rs = pst.executeQuery()) {

                if (rs.next()) {

                    String username = rs.getString("username");
                    String fullName = rs.getString("full_name");
                    String role = ProfileDAO.roleName(rs.getInt("role_id"));
                    String email = rs.getString("email");

                    usernameLabel.setText(username);
                    roleLabel.setText(role);

                    profileNameLabel.setText(fullName);
                    profileRoleLabel.setText(role);

                    profileUsernameLabel.setText(
                            "Username : " + username);

                    profileEmailLabel.setText(
                            "Email : " +
                            (email == null || email.isBlank()
                                    ? "Not Available" : email));

                    joinedDateLabel.setText("Joined Date : -");

                    fullNameField.setText(fullName);
                    usernameField.setText(username);
                    roleField.setText(role);

                    selectedImagePath =
                            rs.getString("profile_picture");

                    if (selectedImagePath != null &&
                            !selectedImagePath.isBlank()) {
                        displayProfileImage(selectedImagePath);
                    } else {
                        profileImageLabel.setGraphic(null);
                        profileImageLabel.setText("👤");
                    }
                }
            }

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage());
        }
    }

    // Change profile photo
    @FXML
    void handleChangePhoto(ActionEvent event) {

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Choose Profile Picture");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Image Files", "*.png", "*.jpg", "*.jpeg"));

        File file = fileChooser.showOpenDialog(
                changePhotoBtn.getScene().getWindow());

        if (file != null) {
            selectedImagePath = file.toURI().toString();
            displayProfileImage(selectedImagePath);
        }
    }

    // Display selected photo
    private void displayProfileImage(String path) {

        try {
            Image image = new Image(path);

            if (image.isError()) {
                throw new IllegalArgumentException(
                        "Unable to load image");
            }

            ImageView imageView = new ImageView(image);
            imageView.setFitWidth(130);
            imageView.setFitHeight(130);
            imageView.setPreserveRatio(true);

            profileImageLabel.setText("");
            profileImageLabel.setGraphic(imageView);

        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR,
                    "Image Error",
                    "Unable to load profile picture.");
        }
    }

    // Save profile changes
    @FXML
    void handleSaveChanges(ActionEvent event) {

        String fullName = fullNameField.getText().trim();
        String newPassword = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (fullName.isEmpty()) {
            showAlert(Alert.AlertType.WARNING,
                    "Validation Error",
                    "Please enter your full name.");
            return;
        }

        if (!newPassword.isEmpty()) {

            if (!newPassword.equals(confirmPassword)) {
                showAlert(Alert.AlertType.WARNING,
                        "Password Error",
                        "Passwords do not match.");
                return;
            }

            if (newPassword.length() < 8) {
                showAlert(Alert.AlertType.WARNING,
                        "Password Error",
                        "Password must contain at least 8 characters.");
                return;
            }
        }

        try {

            // Create ProfileDTO object
            ProfileDTO profile = profileDAO.getProfile(currentUserId);

            if (profile == null) {
                showAlert(Alert.AlertType.ERROR,
                        "Profile Error",
                        "User profile not found.");
                return;
            }

            // Update profile information
            profile.setFullName(fullName);
            profile.setProfilePicture(selectedImagePath);

            boolean updated = profileDAO.updateProfile(profile);

            if (!updated) {
                showAlert(Alert.AlertType.ERROR,
                        "Update Failed",
                        "Unable to update profile.");
                return;
            }

            // Update password if entered
            if (!newPassword.isEmpty()) {

                String hashedPassword = BCrypt.withDefaults()
                        .hashToString(12, newPassword.toCharArray());

                boolean passwordUpdated = profileDAO.updatePassword(
                        currentUserId, hashedPassword);

                if (!passwordUpdated) {
                    showAlert(Alert.AlertType.ERROR,
                            "Password Error",
                            "Unable to update password.");
                    return;
                }
            }

            passwordField.clear();
            confirmPasswordField.clear();

            loadProfile();

            showAlert(Alert.AlertType.INFORMATION,
                    "Success",
                    "Profile updated successfully!");

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(Alert.AlertType.ERROR,
                    "Update Failed",
                    e.getMessage());
        }
    }

    // Reset fields
    @FXML
    void handleReset(ActionEvent event) {

        passwordField.clear();
        confirmPasswordField.clear();

        loadProfile();
    }

    // Logout
    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }

    // Alert method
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