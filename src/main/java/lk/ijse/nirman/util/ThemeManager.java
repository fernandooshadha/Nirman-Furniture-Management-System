package lk.ijse.nirman.util;

import java.net.URL;

import javafx.scene.Scene;
import lk.ijse.nirman.dto.UserSettingsDTO;

/**
 * Switches the window between the Light and Dark theme by adding / removing one
 * extra stylesheet on the Scene. Because the app swaps scene ROOTS when it changes
 * page, the theme stays in place while the user moves around.
 *
 * dark.css is scoped to the "order-root" style class, which every page after login has
 * on its root node. Colours must never be written inline (style="...") in the FXML:
 * an inline style beats any stylesheet and that page would stay light. Put the light
 * colour in a CSS class (see PageBase.css) and its dark override in dark.css.
 */
public final class ThemeManager {

    private static final String DARK_CSS = "/lk/ijse/nirman/css/dark.css";

    private ThemeManager() {
    }

    public static void apply(Scene scene, String theme) {
        if (scene == null) {
            return;
        }
        URL url = ThemeManager.class.getResource(DARK_CSS);
        if (url == null) {
            System.err.println("Theme stylesheet not found: " + DARK_CSS);
            return;
        }
        String dark = url.toExternalForm();
        scene.getStylesheets().remove(dark);
        if (UserSettingsDTO.DARK.equalsIgnoreCase(theme)) {
            scene.getStylesheets().add(dark);
        }
    }
}
