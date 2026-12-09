package com.example.uc8;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC8 — Toggle options while typing.
 * <p>
 * A search field has two options, "Match case" (Alt+C) and "Whole word"
 * (Alt+W), that the user toggles without leaving the field. A quantity field
 * steps by 10 with Page Up and Page Down, next to its own Arrow Up and Arrow
 * Down, which step by 1. These shortcuts belong to their field
 * ({@code listenOn(field)}) and change only local state: the page-wide Ctrl+S
 * of the view keeps working next to them.
 * <p>
 * The quantity shortcut changes the value the user is typing, so it needs
 * {@code resetFocusOnActiveElement()}: without it the server steps the value it
 * had before the last keystrokes and overwrites what the user typed
 * (API-GAPS.md #2). Shift+Arrow Up would be a natural choice too, but the field
 * steps by 1 on any Arrow Up before the shortcut runs, and a shortcut cannot
 * stop that (API-GAPS.md #8). Alt+C and Alt+W are matched by the physical key,
 * so they also work on a Mac, where Option+C types "ç".
 */
@Route(value = "uc8", layout = MainLayout.class)
@PageTitle("UC8 — Toggle options while typing")
@UseCaseDescription("Toggling a field's options with shortcuts without leaving the field")
@Menu(order = 8, title = "UC8 — Toggle while typing")
public class FieldTogglesView extends VerticalLayout {

    private static final List<String> WORDS = List.of("Shortcut", "short",
            "shortcuts", "Keyboard", "keys", "SHORT", "board");

    private final TextField search = new TextField("Search");
    private final Checkbox matchCase = new Checkbox("Match case (Alt+C)");
    private final Checkbox wholeWord = new Checkbox("Whole word (Alt+W)");
    private final UnorderedList results = new UnorderedList();
    private final ShortcutLog log = new ShortcutLog();

    public FieldTogglesView() {
        add(new H1("UC8 — Toggle while typing"));
        add(new Paragraph("Type \"short\" into the search field and press "
                + "Alt+C (Option+C on a Mac) and Alt+W while the cursor "
                + "is still there: the options toggle and the results "
                + "update, and you can keep typing. In the quantity field, "
                + "type a number and press Page Up: it goes up by 10 "
                + "from the number you typed. Ctrl+S still saves the "
                + "page."));

        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addValueChangeListener(event -> filter());
        matchCase.addValueChangeListener(event -> filter());
        wholeWord.addValueChangeListener(event -> filter());
        Shortcuts.addShortcutListener(search, () -> toggle(matchCase),
                Key.KEY_C, KeyModifier.ALT).listenOn(search);
        Shortcuts.addShortcutListener(search, () -> toggle(wholeWord),
                Key.KEY_W, KeyModifier.ALT).listenOn(search);

        IntegerField quantity = new IntegerField("Quantity");
        quantity.setValue(1);
        quantity.setStepButtonsVisible(true);
        Shortcuts
                .addShortcutListener(quantity,
                        () -> step(quantity, 10, "Page Up"), Key.PAGE_UP)
                .listenOn(quantity).resetFocusOnActiveElement();
        Shortcuts
                .addShortcutListener(quantity,
                        () -> step(quantity, -10, "Page Down"), Key.PAGE_DOWN)
                .listenOn(quantity).resetFocusOnActiveElement();

        for (KeyModifier modifier : new KeyModifier[] { KeyModifier.CONTROL,
                KeyModifier.META }) {
            Shortcuts.addShortcutListener(this,
                    () -> log.log("Ctrl+S: saved the page"), Key.KEY_S,
                    modifier).resetFocusOnActiveElement();
        }

        filter();
        add(new HorizontalLayout(search, matchCase, wholeWord), results,
                quantity, log);
    }

    private void toggle(Checkbox option) {
        option.setValue(!option.getValue());
        log.log(option.getLabel() + ": " + (option.getValue() ? "on" : "off"));
    }

    private void step(IntegerField quantity, int by, String shortcut) {
        int from = quantity.getValue() == null ? 0 : quantity.getValue();
        quantity.setValue(from + by);
        log.log(shortcut + ": " + from + " → " + quantity.getValue());
    }

    private void filter() {
        results.removeAll();
        WORDS.stream()
                .filter(word -> matches(word, search.getValue(),
                        matchCase.getValue(), wholeWord.getValue()))
                .forEach(word -> results.add(new ListItem(word)));
    }

    static boolean matches(String word, String query, boolean matchCase,
            boolean wholeWord) {
        if (query.isEmpty()) {
            return true;
        }
        if (wholeWord) {
            int flags = matchCase ? 0 : Pattern.CASE_INSENSITIVE;
            return Pattern.compile(Pattern.quote(query), flags).matcher(word)
                    .matches();
        }
        return matchCase ? word.contains(query)
                : word.toLowerCase(Locale.ROOT)
                        .contains(query.toLowerCase(Locale.ROOT));
    }
}
