package lk.ijse.nirman.services;

import lk.ijse.nirman.dto.ProfileDTO;

public interface ProfileService {

    ProfileDTO getProfile(int userId) throws Exception;

    boolean updateProfile(ProfileDTO profile) throws Exception;

    boolean updatePassword(int userId, String newPassword) throws Exception;
}