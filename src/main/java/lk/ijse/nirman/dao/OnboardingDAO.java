package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import lk.ijse.nirman.db.DBConnection;

/**
 * Remembers which users have already been given the first-time guide.
 * One row per user in `user_onboarding`; the table is created on first use
 * (same approach as DeliveryDAO), so no manual SQL is needed.
 */
public class OnboardingDAO {

    public static final String SHOWN = "SHOWN";
    public static final String COMPLETED = "COMPLETED";
    public static final String SKIPPED = "SKIPPED";

    private static boolean schemaReady = false;

    public void ensureSchema() throws SQLException {
        if (schemaReady) {
            return;
        }
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS user_onboarding ("
                    + "user_id INT NOT NULL PRIMARY KEY, "
                    + "status VARCHAR(12) NOT NULL DEFAULT 'SHOWN', "
                    + "first_login_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP "
                    + "ON UPDATE CURRENT_TIMESTAMP)");
        }
        schemaReady = true;
    }

    /**
     * Call once per login. Returns true only the very first time for this user
     * (and records that the guide has now been shown); every later login gets false.
     * The primary key makes this safe even if two logins race.
     */
    public boolean claimFirstLogin(int userId) throws SQLException {
        ensureSchema();
        String sql = "INSERT IGNORE INTO user_onboarding (user_id, status) VALUES (?, 'SHOWN')";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Records how the first guide ended: COMPLETED (reached the end) or SKIPPED. */
    public void setStatus(int userId, String status) throws SQLException {
        ensureSchema();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE user_onboarding SET status = ? WHERE user_id = ?")) {
            ps.setString(1, status);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }
}
