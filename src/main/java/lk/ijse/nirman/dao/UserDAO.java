package lk.ijse.nirman.dao;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.model.SystemUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    public boolean registerUser(SystemUser user) throws SQLException {
        String sql = "INSERT INTO users " + "(username, password_hash, full_name, role_id, status) " + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
            PreparedStatement pst = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pst.setString(1, user.getUsername());
            pst.setString(2, user.getPasswordHash());
            pst.setString(3, user.getName());
            pst.setInt(4, user.getRoleId());
            pst.setString(5, user.getStatus());

            int affectedRows = pst.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet rs = pst.getGeneratedKeys()) {
                    if (rs.next()) {
                        user.setPersonId(rs.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean isUsernameExists(String username) throws SQLException {
        String sql = "SELECT user_id FROM users WHERE username = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst = connection.prepareStatement(sql)) {

            pst.setString(1, username);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next();
            }
        }
    }

    public SystemUser getUserByUsername(String username)
            throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst = connection.prepareStatement(sql)) {

            pst.setString(1, username);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    SystemUser user = new SystemUser(
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            rs.getInt("role_id"),
                            rs.getString("status")
                    );

                    user.setPersonId(rs.getInt("user_id"));
                    user.setName(rs.getString("full_name"));
                    return user;
                }
            }
        }
        return null;
    }

    public SystemUser getUserById(int userId) throws SQLException {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst = connection.prepareStatement(sql)) {

            pst.setInt(1, userId);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    SystemUser user = new SystemUser(
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            rs.getInt("role_id"),
                            rs.getString("status")
                    );
                    user.setPersonId(rs.getInt("user_id"));
                    user.setName(rs.getString("full_name"));

                    return user;
                }
            }
        }

        return null;
    }

    public boolean updateUserStatus(int userId, String status)
            throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE user_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst = connection.prepareStatement(sql)) {

            pst.setString(1, status);
            pst.setInt(2, userId);

            return pst.executeUpdate() > 0;
        }
    }

    public boolean updatePassword(int userId, String passwordHash)
            throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst = connection.prepareStatement(sql)) {

            pst.setString(1, passwordHash);
            pst.setInt(2, userId);

            return pst.executeUpdate() > 0;
        }
    }

    public List<SystemUser> getAllUsers() throws SQLException {
        List<SystemUser> userList = new ArrayList<>();

        String sql = "SELECT * FROM users";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst = connection.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                SystemUser user = new SystemUser(
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getInt("role_id"),
                        rs.getString("status")
                );

                user.setPersonId(rs.getInt("user_id"));
                user.setName(rs.getString("full_name"));

                userList.add(user);
            }
        }

        return userList;
    }
}
