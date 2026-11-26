package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.UserSettingsDTO;

/**
 * Data access for the `user_settings` table (one row per user, user_id is UNIQUE)
 * plus the low-stock query used by the stock notification.
 */
public class SettingDAO {

    /** The user's saved settings, or the defaults when they have never saved any. */
    public UserSettingsDTO get(int userId) throws SQLException {
        String sql = "SELECT theme, notifications_enabled, email_notifications FROM user_settings WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new UserSettingsDTO(
                            rs.getString("theme"),
                            rs.getBoolean("notifications_enabled"),
                            rs.getBoolean("email_notifications"));
                }
            }
        }
        return new UserSettingsDTO();
    }

    /** Inserts the row on first save, updates it afterwards. */
    public boolean save(int userId, UserSettingsDTO s) throws SQLException {
        String sql = "INSERT INTO user_settings (user_id, theme, notifications_enabled, email_notifications) "
                + "VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE theme = VALUES(theme), "
                + "notifications_enabled = VALUES(notifications_enabled), "
                + "email_notifications = VALUES(email_notifications)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, s.getTheme());
            ps.setBoolean(3, s.isNotificationsEnabled());
            ps.setBoolean(4, s.isEmailNotifications());
            return ps.executeUpdate() > 0;
        }
    }

    /** Items at or below their reorder level, lowest stock first. Each entry is "Name (CODE): 2 left, reorder at 5". */
    public List<String> getLowStockLines() throws SQLException {
        String sql = "SELECT name, code, qty_on_hand, reorder_level FROM furniture "
                + "WHERE is_deleted = 0 AND qty_on_hand <= reorder_level "
                + "ORDER BY qty_on_hand ASC, name ASC";
        List<String> lines = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int qty = rs.getInt("qty_on_hand");
                lines.add(rs.getString("name") + " (" + rs.getString("code") + "): "
                        + (qty == 0 ? "OUT OF STOCK" : qty + " left")
                        + ", reorder at " + rs.getInt("reorder_level"));
            }
        }
        return lines;
    }
}
