package lk.ijse.nirman.guide;

import java.util.Collections;
import java.util.List;

import lk.ijse.nirman.util.UserRole;

/** One screen of the first-time guide: a title, a short message and the sidebar pages to light up. */
public final class GuideStep {

    private final String title;
    private final String message;
    private final List<UserRole.Page> highlights;

    public GuideStep(String title, String message, List<UserRole.Page> highlights) {
        this.title = title;
        this.message = message;
        this.highlights = Collections.unmodifiableList(highlights);
    }

    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public List<UserRole.Page> getHighlights() { return highlights; }
}
