package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.util.UserRole;

/** Makes sure every role of {@link UserRole} exists in the roles table (users.role_id is a foreign key to it). */
public class RoleDAO {

    private static boolean ready = false;

    /** Safe to call many times: existing rows are left alone. */
    public void ensureRoles() throws SQLException {
        if (ready) {
            return;
        }
        String sql = "INSERT IGNORE INTO roles (role_id, role_name) VALUES (?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (UserRole role : UserRole.values()) {
                ps.setInt(1, role.getRoleId());
                ps.setString(2, role.getRegisterName());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        ready = true;
    }
}
