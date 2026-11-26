package lk.ijse.nirman.services;

import at.favre.lib.crypto.bcrypt.BCrypt;

import lk.ijse.nirman.dao.UserDAO;
import lk.ijse.nirman.model.SystemUser;
import lk.ijse.nirman.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class UserService {

    private final UserDAO userDAO;

    public UserService() {
        userDAO = new UserDAO();
    }

    public boolean registerUser(String username,
                                String password,
                                String fullName,
                                int roleId) throws SQLException {

        if (!ValidationUtil.isValidUsername(username)) {
            throw new IllegalArgumentException(
                    "Username must contain 4-20 characters."
            );
        }

        if (!ValidationUtil.isValidPassword(password)) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        if (!ValidationUtil.isValidName(fullName)) {
            throw new IllegalArgumentException(
                    "Please enter a valid full name."
            );
        }

        if (roleId <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid user role."
            );
        }

        if (userDAO.isUsernameExists(username)) {
            throw new IllegalArgumentException(
                    "Username already exists."
            );
        }

        String hashedPassword = BCrypt.withDefaults()
                .hashToString(12, password.toCharArray());

        SystemUser user = new SystemUser(
                username,
                hashedPassword,
                roleId,
                "ACTIVE"
        );

        user.setName(fullName);

        return userDAO.registerUser(user);
    }

    public SystemUser login(String username,
                            String password) throws SQLException {

        if (!ValidationUtil.isNotEmpty(username)
                || !ValidationUtil.isNotEmpty(password)) {
            return null;
        }

        SystemUser user = userDAO.getUserByUsername(username);

        if (user == null) {
            return null;
        }

        if (!user.isActive()) {
            return null;
        }

        BCrypt.Result result = BCrypt.verifyer().verify(
                password.toCharArray(),
                user.getPasswordHash()
        );

        if (result.verified) {
            return user;
        }

        return null;
    }

    public boolean changePassword(int userId,
                                  String currentPassword,
                                  String newPassword) throws SQLException {

        if (!ValidationUtil.isValidPassword(newPassword)) {
            throw new IllegalArgumentException(
                    "New password must contain at least 8 characters."
            );
        }

        SystemUser user = userDAO.getUserById(userId);

        if (user == null || !user.isActive()) {
            return false;
        }

        BCrypt.Result result = BCrypt.verifyer().verify(
                currentPassword.toCharArray(),
                user.getPasswordHash()
        );

        if (!result.verified) {
            return false;
        }

        String newPasswordHash = BCrypt.withDefaults()
                .hashToString(12, newPassword.toCharArray());

        return userDAO.updatePassword(userId, newPasswordHash);
    }

    public boolean updateUserStatus(int userId,
                                    String status) throws SQLException {

        if (!"ACTIVE".equalsIgnoreCase(status)
                && !"DISABLED".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException(
                    "Invalid user status."
            );
        }

        return userDAO.updateUserStatus(
                userId,
                status.toUpperCase()
        );
    }

    public List<SystemUser> getAllUsers() throws SQLException {
        return userDAO.getAllUsers();
    }

    public SystemUser getUserById(int userId) throws SQLException {
        return userDAO.getUserById(userId);
    }

    public boolean isUsernameExists(String username)
            throws SQLException {

        return userDAO.isUsernameExists(username);
    }
}
