package lk.ijse.nirman.services.custom.impl;

import at.favre.lib.crypto.bcrypt.BCrypt;
import lk.ijse.nirman.dao.ProfileDAO;
import lk.ijse.nirman.dto.ProfileDTO;
import lk.ijse.nirman.services.ProfileService;

public class ProfileServiceImpl implements ProfileService {

    private final ProfileDAO profileDAO = new ProfileDAO();

    @Override
    public ProfileDTO getProfile(int userId) throws Exception {

        if (userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID.");
        }

        return profileDAO.getProfile(userId);
    }

    @Override
    public boolean updateProfile(ProfileDTO profile) throws Exception {

        if (profile == null) {
            throw new IllegalArgumentException("Profile details are required.");
        }

        if (profile.getUserId() <= 0) {
            throw new IllegalArgumentException("Invalid user ID.");
        }

        if (profile.getFullName() == null || profile.getFullName().isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        return profileDAO.updateProfile(profile);
    }

    @Override
    public boolean updatePassword(int userId, String newPassword) throws Exception {

        if (userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID.");
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        String hashedPassword = BCrypt.withDefaults()
                .hashToString(12, newPassword.toCharArray());

        return profileDAO.updatePassword(userId, hashedPassword);
    }
}