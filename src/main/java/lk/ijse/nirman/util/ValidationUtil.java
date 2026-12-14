package lk.ijse.nirman.util;

import java.util.regex.Pattern;

public class ValidationUtil {

    private ValidationUtil() {
    }

    public static boolean isNotEmpty(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        if (!isNotEmpty(email)) {
            return false;
        }

        String emailRegex =
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

        return Pattern.matches(emailRegex, email);
    }

    public static boolean isValidPhone(String phone) {
        if (!isNotEmpty(phone)) {
            return false;
        }

        return phone.matches("^[0-9]{10}$");
    }

    public static boolean isValidUsername(String username) {
        if (!isNotEmpty(username)) {
            return false;
        }

        return username.matches("^[A-Za-z0-9_]{4,20}$");
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 8;
    }

    public static boolean isValidAmount(double amount) {
        return Double.isFinite(amount) && amount >= 0;
    }

    public static boolean isValidQuantity(int quantity) {
        return quantity > 0;
    }

    public static boolean isNonNegative(double value) {
        return Double.isFinite(value) && value >= 0;
    }

    public static boolean isValidName(String name) {
        if (!isNotEmpty(name)) {
            return false;
        }

        return name.matches("^[A-Za-z\\s.'-]+$");
    }

    public static boolean isValidInteger(String value) {
        if (!isNotEmpty(value)) {
            return false;
        }

        try {
            Integer.parseInt(value.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
