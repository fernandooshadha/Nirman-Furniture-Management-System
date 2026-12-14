package lk.ijse.nirman.guide;

import java.util.List;

import javafx.application.Platform;
import javafx.scene.Scene;
import lk.ijse.nirman.dao.OnboardingDAO;
import lk.ijse.nirman.model.SystemUser;
import lk.ijse.nirman.util.SessionManager;
import lk.ijse.nirman.util.UserRole;

/**
 * Entry point of the first-time guide.
 *
 *  - {@link #showIfFirstLogin}: called right after login. Shows the assistant only on a user's very
 *    first login; from the second login on it does nothing.
 *  - {@link #replay}: lets the user open the guide again on purpose (Settings > Replay guide).
 *
 * Nothing here ever throws: a problem with the guide must not stop anyone from using the system.
 */
public final class OnboardingGuide {

    private static AssistantWindow current;

    private OnboardingGuide() {
    }

    public static void showIfFirstLogin(Scene scene) {
        try {
            int userId = SessionManager.getCurrentUserId();
            if (userId <= 0 || scene == null) {
                return;
            }
            if (!new OnboardingDAO().claimFirstLogin(userId)) {
                return;                      // has been guided before: stay out of the way
            }
            Platform.runLater(() -> open(scene, userId, true));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void replay(Scene scene) {
        int userId = SessionManager.getCurrentUserId();
        if (userId > 0) {
            open(scene, userId, false);
        }
    }

    private static void open(Scene scene, int userId, boolean firstTime) {
        try {
            UserRole role = UserRole.current();
            if (role == null || scene == null || scene.getWindow() == null || !scene.getWindow().isShowing()) {
                return;
            }
            if (current != null) {
                current.close();
            }

            List<GuideStep> steps = GuideContent.stepsFor(role, firstName(SessionManager.getLoggedInUser()));
            AssistantWindow window = new AssistantWindow(scene, role, steps, completed -> {
                if (firstTime) {
                    remember(userId, completed ? OnboardingDAO.COMPLETED : OnboardingDAO.SKIPPED);
                }
            });
            current = window;
            window.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Saves how the first guide ended, off the UI thread. A failure here is harmless. */
    private static void remember(int userId, String status) {
        Thread t = new Thread(() -> {
            try {
                new OnboardingDAO().setStatus(userId, status);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "onboarding-status");
        t.setDaemon(true);
        t.start();
    }

    private static String firstName(SystemUser user) {
        if (user == null) {
            return "there";
        }
        String name = user.getName();
        if (name != null && !name.trim().isEmpty()) {
            return name.trim().split("\\s+")[0];
        }
        String username = user.getUsername();
        return username == null || username.isEmpty() ? "there" : username;
    }
}
