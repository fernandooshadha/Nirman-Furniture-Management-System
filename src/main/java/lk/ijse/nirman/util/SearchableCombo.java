package lk.ijse.nirman.util;

import java.util.List;
import java.util.function.Function;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/**
 * Turns a plain ComboBox into a "type to search" dropdown.
 *
 * The user can open the list and pick an item (the label shows the ID together with
 * the name), or start typing any part of the ID / name / code and the list shrinks to
 * the matching rows. This removes the need to switch to another page just to look up an ID.
 */
public final class SearchableCombo {

    private SearchableCombo() {
    }

    /** Handle returned by install() so the controller can reload the list later. */
    public static final class Handle<T> {
        private final ComboBox<T> combo;
        private final ObservableList<T> master;
        private final FilteredList<T> filtered;

        private Handle(ComboBox<T> combo, ObservableList<T> master, FilteredList<T> filtered) {
            this.combo = combo;
            this.master = master;
            this.filtered = filtered;
        }

        /** Replaces every item in the dropdown (e.g. after reloading from the database). */
        public void setItems(List<T> items) {
            combo.getSelectionModel().clearSelection();
            combo.getEditor().clear();
            filtered.setPredicate(t -> true);
            master.setAll(items);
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
        public T find(java.util.function.Predicate<T> test) {
            for (T item : master) {
                if (test.test(item)) {
                    return item;
                }
            }
            return null;
        }

        /** Shows the given item as the current choice. */
        public void select(T item) {
            filtered.setPredicate(t -> true);
            combo.setValue(item);
        }

        public void clear() {
            combo.getSelectionModel().clearSelection();
            combo.setValue(null);
            combo.getEditor().clear();
            filtered.setPredicate(t -> true);
        }
    }

    public static <T> Handle<T> install(ComboBox<T> combo, Function<T, String> label) {
        ObservableList<T> master = FXCollections.observableArrayList();
        FilteredList<T> filtered = new FilteredList<>(master, t -> true);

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
        boolean[] updating = {false};

        editor.textProperty().addListener((obs, oldText, newText) -> {
            if (updating[0]) {
                return;
            }
            T selected = combo.getSelectionModel().getSelectedItem();
            if (selected != null && label.apply(selected).equals(newText)) {
                return; // text was set because the user picked an item
            }
            String typed = newText == null ? "" : newText;
            Platform.runLater(() -> {
                updating[0] = true;
                try {
                    String needle = typed.trim().toLowerCase();
                    filtered.setPredicate(item -> needle.isEmpty()
                            || label.apply(item).toLowerCase().contains(needle));
                    // filtering can clear the editor text - put back what the user typed
                    if (!typed.equals(editor.getText())) {
                        editor.setText(typed);
                        editor.positionCaret(typed.length());
                    }
                } finally {
                    updating[0] = false;
                }
                if (editor.isFocused() && !combo.isShowing() && !filtered.isEmpty()) {
                    combo.show();
                }
            });
        });

        return new Handle<>(combo, master, filtered);
    }
}
