package lk.ijse.nirman.dao;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.ProfileDTO;

import java.sql.*;

public class ProfileDAO {

    // users table stores role_id, so map it to a display name here.
    // Adjust these ids/names if your roles table uses different values.
    public static String roleName(int roleId) {
        lk.ijse.nirman.util.UserRole role = lk.ijse.nirman.util.UserRole.fromId(roleId);
        return role == null ? "Role " + roleId : role.getRegisterName();
    }

    public boolean updateProfilePicture(int userId, String imagePath)
            throws SQLException {

        String sql = """
                INSERT INTO user_profiles (user_id, profile_picture)
                VALUES (?, ?)
                ON DUPLICATE KEY UPDATE
                profile_picture = VALUES(profile_picture)
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);
            statement.setString(2, imagePath);

            return statement.executeUpdate() > 0;
        }
    }

    public ProfileDTO getProfile(int userId) throws SQLException {

        String sql = """
                SELECT u.user_id, u.username, u.full_name, u.role_id,
                       p.email, p.phone, p.address,
                       p.profile_picture, p.created_at
                FROM users u
                LEFT JOIN user_profiles p ON u.user_id = p.user_id
                WHERE u.user_id = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    ProfileDTO profile = new ProfileDTO();

                    profile.setUserId(result.getInt("user_id"));
                    profile.setUsername(result.getString("username"));
                    profile.setFullName(result.getString("full_name"));
                    profile.setRole(roleName(result.getInt("role_id")));
                    profile.setEmail(result.getString("email"));
                    profile.setPhone(result.getString("phone"));
                    profile.setAddress(result.getString("address"));
                    profile.setProfilePicture(result.getString("profile_picture"));

                    Timestamp createdAt = result.getTimestamp("created_at");
                    if (createdAt != null) {
                        profile.setCreatedAt(createdAt.toLocalDateTime());
                    }

                    return profile;
                }
            }
        }

        return null;
    }

    public boolean updateProfile(ProfileDTO profile) throws SQLException {

        String userSQL = """
                UPDATE users SET full_name = ?
                WHERE user_id = ?
                """;

        String profileSQL = """
                INSERT INTO user_profiles
                (user_id, email, phone, address, profile_picture)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                email = VALUES(email),
                phone = VALUES(phone),
                address = VALUES(address),
                profile_picture = VALUES(profile_picture)
                """;

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                try (PreparedStatement userStatement =
                             connection.prepareStatement(userSQL)) {

                    userStatement.setString(1, profile.getFullName());
                    userStatement.setInt(2, profile.getUserId());

                    if (userStatement.executeUpdate() == 0) {
                        throw new SQLException("User was not found.");
                    }
                }

                try (PreparedStatement profileStatement =
                             connection.prepareStatement(profileSQL)) {

                    profileStatement.setInt(1, profile.getUserId());
                    profileStatement.setString(2, profile.getEmail());
                    profileStatement.setString(3, profile.getPhone());
                    profileStatement.setString(4, profile.getAddress());
                    profileStatement.setString(5, profile.getProfilePicture());

                    profileStatement.executeUpdate();
                }

                connection.commit();
                return true;

            } catch (SQLException e) {
                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public boolean updatePassword(int userId, String hashedPassword) throws SQLException {

        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, hashedPassword);
            statement.setInt(2, userId);

            return statement.executeUpdate() > 0;
        }
    }
}