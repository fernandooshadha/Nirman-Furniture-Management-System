package lk.ijse.nirman.util;

import javafx.scene.control.Label;
import lk.ijse.nirman.model.SystemUser;

/** Fills the banner (welcome text, user name, role) the same way on every role dashboard. */
public final class DashboardHeader {

    private DashboardHeader() {
    }

    public static void fill(Label welcomeLabel, Label usernameLabel, Label roleLabel) {
        SystemUser user = SessionManager.getLoggedInUser();

        String shown = "Guest";
        if (user != null) {
            String name = user.getName();
            shown = (name != null && !name.trim().isEmpty()) ? name.trim() : user.getUsername();
        }

        if (welcomeLabel != null) {
            welcomeLabel.setText("Welcome, " + shown);
        }
        if (usernameLabel != null) {
            usernameLabel.setText(shown);
        }
        if (roleLabel != null) {
            roleLabel.setText(UserRole.currentDisplayName());
        }
    }
}
