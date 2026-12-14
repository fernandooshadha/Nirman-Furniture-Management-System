package lk.ijse.nirman.util;

import lk.ijse.nirman.model.SystemUser;

public class SessionManager {

    private static SystemUser loggedInUser;

    private SessionManager() {
    }

    public static void setLoggedInUser(SystemUser user) {
        loggedInUser = user;
    }

    public static SystemUser getLoggedInUser() {
        return loggedInUser;
    }

    public static boolean isLoggedIn() {
        return loggedInUser != null;
    }

    public static int getCurrentUserId() {
        if (loggedInUser != null) {
            return loggedInUser.getPersonId();
        }
        return -1;
    }

    public static int getUserId() {
        return getCurrentUserId();
    }

    public static String getCurrentUsername() {
        if (loggedInUser != null) {
            return loggedInUser.getUsername();
        }
        return null;
    }

    public static int getCurrentRoleId() {
        if (loggedInUser != null) {
            return loggedInUser.getRoleId();
        }
        return -1;
    }

    public static void logout() {
        CartSession.clearCart();
        loggedInUser = null;
    }
}