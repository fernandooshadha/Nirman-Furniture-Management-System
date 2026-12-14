package lk.ijse.nirman.services;

import at.favre.lib.crypto.bcrypt.BCrypt;
import jakarta.mail.MessagingException;
import lk.ijse.nirman.db.DBConnection;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PasswordResetService {

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 5;

    private final SecureRandom random = new SecureRandom();
    private final EmailService emailService = new EmailService();

    private final Map<String, OtpData> pendingOtps =
            new ConcurrentHashMap<>();

    private static class OtpData {

        private final String hashedOtp;
        private final Instant expiryTime;
        private int attempts;
        private boolean verified;

        private OtpData(String hashedOtp) {
            this.hashedOtp = hashedOtp;
            this.expiryTime = Instant.now().plusSeconds(
                    OTP_EXPIRY_MINUTES * 60
            );
            this.attempts = 0;
            this.verified = false;
        }
    }

    // STEP 1: Send OTP
    public synchronized void sendOtp(String username)
            throws SQLException, MessagingException {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }

        String cleanUsername = username.trim();

        String sql = "SELECT username FROM users WHERE username = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst = connection.prepareStatement(sql)) {

            pst.setString(1, cleanUsername);

            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Invalid request.");
                }
            }
        }

        String otp = String.format("%06d", random.nextInt(1_000_000));

        // Send the email before storing the new OTP.
        emailService.sendVerificationCode(cleanUsername, otp);

        pendingOtps.put(
                cleanUsername,
                new OtpData(hashOtp(otp))
        );
    }

    // STEP 2: Verify OTP
    public synchronized boolean verifyOtp(
            String username,
            String enteredOtp) {

        if (username == null || enteredOtp == null
                || !enteredOtp.matches("\\d{6}")) {
            return false;
        }

        String key = username.trim();
        OtpData data = pendingOtps.get(key);

        if (data == null || data.verified) {
            return false;
        }

        if (!Instant.now().isBefore(data.expiryTime)) {
            pendingOtps.remove(key);
            return false;
        }

        if (data.attempts >= MAX_ATTEMPTS) {
            pendingOtps.remove(key);
            return false;
        }

        data.attempts++;

        boolean valid = MessageDigest.isEqual(
                data.hashedOtp.getBytes(StandardCharsets.UTF_8),
                hashOtp(enteredOtp).getBytes(StandardCharsets.UTF_8)
        );

        if (valid) {
            // Keep the verified OTP state for the reset step.
            data.verified = true;
            return true;
        }

        if (data.attempts >= MAX_ATTEMPTS) {
            pendingOtps.remove(key);
        }

        return false;
    }

    // STEP 3: Reset password
    public synchronized boolean resetPassword(
            String username,
            String newPassword) throws SQLException {

        if (username == null || newPassword == null) {
            return false;
        }

        if (newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        String key = username.trim();
        OtpData data = pendingOtps.get(key);

        if (data == null || !data.verified) {
            return false;
        }

        if (!Instant.now().isBefore(data.expiryTime)) {
            pendingOtps.remove(key);
            return false;
        }

        String hashedPassword = BCrypt.withDefaults()
                .hashToString(12, newPassword.toCharArray());

        String sql = """
                UPDATE users
                SET password_hash = ?
                WHERE username = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pst = connection.prepareStatement(sql)) {

            pst.setString(1, hashedPassword);
            pst.setString(2, key);

            int updatedRows = pst.executeUpdate();

            if (updatedRows == 1) {
                // OTP cannot be reused.
                pendingOtps.remove(key);
                return true;
            }

            return false;
        }
    }

    // Hash OTP using SHA-256
    private String hashOtp(String otp) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    otp.getBytes(StandardCharsets.UTF_8)
            );

            StringBuilder result = new StringBuilder();

            for (byte b : hash) {
                result.append(String.format("%02x", b));
            }

            return result.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable.", e
            );
        }
    }
}
