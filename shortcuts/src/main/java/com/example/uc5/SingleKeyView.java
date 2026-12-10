package com.example.uc5;

import java.util.ArrayList;
import java.util.List;

import com.example.MissingAPI;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;

/**
 * UC5 — Single-key shortcuts.
 * <p>
 * Like many web apps, the view has shortcuts without a modifier: "/" moves the
 * focus to the search field and "N" adds a new item. They must only run when
 * the user is not typing: "n" typed into the notes is a letter, not a command.
 * <p>
 * Flow's {@code addFocusShortcut} and {@code Shortcuts.addShortcutListener}
 * listen page-wide and cannot skip key presses typed into a field (API-GAPS.md
 * #4): the letter is not typed, the shortcut runs instead. The view uses
 * {@link MissingAPI#addShortcutOutsideFields} by default and lets the reader
 * switch to Flow's API to see the difference. Two-key sequences, such as "g"
 * then "i", have no API at all (API-GAPS.md #6).
 */
@Route(value = "uc5", layout = MainLayout.class)
@PageTitle("UC5 — Single-key shortcuts")
@UseCaseDescription("Using \"/\" and \"N\" as shortcuts without blocking typing")
@Menu(order = 5, title = "UC5 — Single-key shortcuts")
public class SingleKeyView extends VerticalLayout {

    private final TextField search = new TextField("Search");
    private final UnorderedList items = new UnorderedList();
    private final ShortcutLog log = new ShortcutLog();
    private final List<Registration> shortcuts = new ArrayList<>();

    public SingleKeyView() {
        add(new H1("UC5 — Single-key shortcuts"));
        add(new Paragraph("Click outside the fields and press \"/\": the "
                + "search field gets focus. Press \"N\" outside the fields: "
                + "a new item is added. Now type a sentence with the letter "
                + "\"n\" and a \"/\" into the notes: the characters are "
                + "typed and nothing else happens. Clear the checkbox to "
                + "use Flow's shortcut API alone and try the notes again."));

        TextArea notes = new TextArea("Notes");
        notes.setWidthFull();

        Checkbox outsideFields = new Checkbox(
                "Ignore keys typed into fields (workaround)", true);
        outsideFields
                .addValueChangeListener(event -> register(event.getValue()));
        register(true);

        add(outsideFields, search, notes, items, log);
    }

    private void register(boolean outsideFields) {
        shortcuts.forEach(Registration::remove);
        shortcuts.clear();
        if (outsideFields) {
            shortcuts.add(MissingAPI.addShortcutOutsideFields(this,
                    this::focusSearch, Key.SLASH));
            shortcuts.add(MissingAPI.addShortcutOutsideFields(this,
                    this::addItem, Key.KEY_N));
        } else {
            shortcuts.add(search.addFocusShortcut(Key.SLASH));
            shortcuts.add(Shortcuts.addShortcutListener(this, this::addItem,
                    Key.KEY_N));
        }
    }

    private void focusSearch() {
        search.focus();
        log.log("/: focused the search field");
    }

    private void addItem() {
        items.add(new ListItem("Item " + (items.getComponentCount() + 1)));
        log.log("N: added item " + items.getComponentCount());
    }
}
