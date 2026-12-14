package lk.ijse.nirman.dto;

/** One user's row of the `user_settings` table (language is left at its database default). */
public class UserSettingsDTO {

    public static final String LIGHT = "Light";
    public static final String DARK = "Dark";

    private String theme = LIGHT;
    private boolean notificationsEnabled = true;
    private boolean emailNotifications = false;

    public UserSettingsDTO() {
    }

    public UserSettingsDTO(String theme, boolean notificationsEnabled, boolean emailNotifications) {
        this.theme = DARK.equalsIgnoreCase(theme) ? DARK : LIGHT;
        this.notificationsEnabled = notificationsEnabled;
        this.emailNotifications = emailNotifications;
    }

    public String getTheme() { return theme; }

    /** Anything other than "Dark" falls back to "Light". */
    public void setTheme(String theme) {
        this.theme = DARK.equalsIgnoreCase(theme) ? DARK : LIGHT;
    }

    public boolean isDark() { return DARK.equals(theme); }

    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(boolean notificationsEnabled) { this.notificationsEnabled = notificationsEnabled; }

    public boolean isEmailNotifications() { return emailNotifications; }
    public void setEmailNotifications(boolean emailNotifications) { this.emailNotifications = emailNotifications; }
}
