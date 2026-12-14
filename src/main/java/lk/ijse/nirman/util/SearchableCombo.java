package lk.ijse.nirman.util;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.StringConverter;

/**
 * Turns a plain ComboBox into a "type to search" dropdown.
 *
 * The user can open the list and pick an item (the label shows the ID together with
 * the name), or start typing any part of the ID / name / code and the list shrinks to
 * the matching rows. This removes the need to switch to another page just to look up an ID.
 *
 * Behaviour notes (these were the source of the old dropdown bugs):
 *  - Filtering is done once per UI pulse using the text that is in the editor *right now*,
 *    so fast typing can no longer revert characters or jump the caret to the end.
 *  - After an item is picked the list goes back to showing every item.
 *  - The popup only opens by itself while the user is typing - never because the code
 *    cleared, selected or reloaded the combo.
 *  - While the combo is changing its own state, isBusy() is true. Controllers must ignore
 *    onAction / valueProperty events in that window, because JavaFX clears the value when
 *    the filter hides the selected row and that is not a choice made by the user.
 */
public final class SearchableCombo {

    private SearchableCombo() {
    }

    /** Handle returned by install() so the controller can reload the list later. */
    public static final class Handle<T> {
        private final ComboBox<T> combo;
        private final ObservableList<T> master;
        private final FilteredList<T> filtered;

        private boolean busy;          // we are changing the list/selection ourselves
        private boolean filterQueued;  // a filter pass is already waiting for the next pulse
        private boolean userTyping;    // the last text change came from the keyboard

        private Handle(ComboBox<T> combo, ObservableList<T> master, FilteredList<T> filtered) {
            this.combo = combo;
            this.master = master;
            this.filtered = filtered;
        }

        /**
         * True while this class is changing the list, selection or editor text itself
         * (filtering, clear(), select(), setItems()). Value/action listeners should
         * ignore events that arrive while this is true.
         */
        public boolean isBusy() {
            return busy;
        }

        private void quietly(Runnable work) {
            boolean before = busy;
            busy = true;
            try {
                work.run();
            } finally {
                busy = before;
            }
        }

        /** Replaces every item in the dropdown (e.g. after reloading from the database). */
        public void setItems(List<T> items) {
            quietly(() -> {
                combo.getSelectionModel().clearSelection();
                combo.setValue(null);
                combo.getEditor().clear();
                filtered.setPredicate(t -> true);
                master.setAll(items);
            });
        }

        /** Selected item, or the single item the typed text points to, or null. */
        public T getSelected() {
            String text = combo.getEditor().getText();
            if (text == null || text.isBlank()) {
                return null; // field was emptied -> nothing chosen
            }
            T value = combo.getValue();
            if (value != null && combo.getConverter().toString(value).equals(text)) {
                return value;
            }
            return combo.getConverter().fromString(text);
        }

        /** First item in the full (unfiltered) list that matches, or null. */
        public T find(Predicate<T> test) {
            for (T item : master) {
                if (test.test(item)) {
                    return item;
                }
            }
            return null;
        }

        /** Shows the given item as the current choice. */
        public void select(T item) {
            quietly(() -> {
                filtered.setPredicate(t -> true);
                combo.setValue(item);
            });
        }

        public void clear() {
            quietly(() -> {
                combo.getSelectionModel().clearSelection();
                combo.setValue(null);
                combo.getEditor().clear();
                filtered.setPredicate(t -> true);
            });
        }
    }

    public static <T> Handle<T> install(ComboBox<T> combo, Function<T, String> label) {
        ObservableList<T> master = FXCollections.observableArrayList();
        FilteredList<T> filtered = new FilteredList<>(master, t -> true);
        Handle<T> handle = new Handle<>(combo, master, filtered);

        combo.setEditable(true);
        combo.setItems(filtered);
        combo.setVisibleRowCount(8);

        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : label.apply(item);
            }

            @Override
            public T fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                String wanted = text.trim();
                for (T item : master) {
                    if (label.apply(item).equalsIgnoreCase(wanted)) {
                        return item;
                    }
                }
                // typed text narrowed the list to exactly one row -> that is the choice
                if (filtered.size() == 1) {
                    return filtered.get(0);
                }
                return null;
            }
        });

        TextField editor = combo.getEditor();

        // Remember that the change came from the keyboard, so only real typing opens the popup.
        editor.addEventFilter(KeyEvent.KEY_TYPED, e -> {
            String ch = e.getCharacter();
            if (ch != null && !ch.isEmpty() && ch.charAt(0) >= 32 && ch.charAt(0) != 127
                    && !e.isControlDown() && !e.isMetaDown()) {
                handle.userTyping = true;
            }
        });
        editor.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.BACK_SPACE || e.getCode() == KeyCode.DELETE) {
                handle.userTyping = true;
            }
        });

        editor.textProperty().addListener((obs, oldText, newText) -> {
            if (handle.busy) {
                return;
            }
            T chosen = combo.getValue();
            if (chosen == null) {
                chosen = combo.getSelectionModel().getSelectedItem();
            }
            if (chosen != null && label.apply(chosen).equals(newText)) {
                return; // text was set because the user picked an item
            }
            if (handle.filterQueued) {
                return; // the queued pass reads the latest text anyway
            }
            handle.filterQueued = true;
            Platform.runLater(() -> applyFilter(combo, handle, filtered, label));
        });

        // After a pick, show the whole list again (the old filter used to stay active).
        combo.valueProperty().addListener((obs, oldItem, newItem) -> {
            if (handle.busy || newItem == null) {
                return;
            }
            Platform.runLater(() -> handle.quietly(() -> {
                if (filtered.size() != master.size()) {
                    filtered.setPredicate(t -> true);
                }
            }));
        });

        return handle;
    }

    private static <T> void applyFilter(ComboBox<T> combo, Handle<T> handle,
                                        FilteredList<T> filtered, Function<T, String> label) {
        handle.filterQueued = false;
        TextField editor = combo.getEditor();

        // always use what is in the editor now, not what it was when the event fired
        String text = editor.getText() == null ? "" : editor.getText();
        int caret = Math.min(editor.getCaretPosition(), text.length());
        String needle = text.trim().toLowerCase();

        handle.quietly(() -> {
            filtered.setPredicate(item -> needle.isEmpty()
                    || label.apply(item).toLowerCase().contains(needle));
            // hiding the selected row makes JavaFX clear the editor - put the typed text back
            if (!text.equals(editor.getText())) {
                editor.setText(text);
            }
            editor.positionCaret(caret);
        });

        boolean typed = handle.userTyping;
        handle.userTyping = false;
        if (typed && editor.isFocused() && !combo.isShowing() && !filtered.isEmpty()) {
            combo.show();
        }
    }
}
