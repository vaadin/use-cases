package com.example.uc10;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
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

/**
 * UC10 — Enter sends.
 * <p>
 * In a chat message box, Enter sends the message and Shift+Enter starts a new
 * line, as in most chat apps. In the search field above the chat, Enter
 * searches instead. Each Enter shortcut uses {@code listenOn(field)}, so the
 * two never interfere.
 * <p>
 * The modifiers of a shortcut must match exactly, so the plain Enter shortcut
 * does not run for Shift+Enter, and the text area inserts the line break. Both
 * shortcuts need {@code resetFocusOnActiveElement()} to get the text that was
 * just typed (API-GAPS.md #2). Even a text field, which sends its value on
 * Enter, does not do so here: the shortcut prevents the Enter's default. The
 * shortcut also runs for the Enter that confirms a word in an input method
 * editor (Chinese, Japanese, Korean), which sends half-composed text
 * (API-GAPS.md #7).
 */
@Route(value = "uc10", layout = MainLayout.class)
@PageTitle("UC10 — Enter sends")
@UseCaseDescription("Sending a chat message with Enter while Shift+Enter starts a new line")
@Menu(order = 10, title = "UC10 — Enter sends")
public class ChatComposerView extends VerticalLayout {

    private final UnorderedList messages = new UnorderedList();
    private final TextArea message = new TextArea("Message");
    private final ShortcutLog log = new ShortcutLog();

    public ChatComposerView() {
        add(new H1("UC10 — Enter sends"));
        add(new Paragraph("Type a message and press Enter: it is sent. Press "
                + "Shift+Enter to start a new line instead. In the search "
                + "field, Enter searches the sent messages."));

        TextField search = new TextField("Search messages");
        Shortcuts.addShortcutListener(search, () -> {
            String query = search.getValue().strip();
            long found = messages.getChildren()
                    .filter(item -> item.getElement().getText().contains(query))
                    .count();
            log.log("Enter in search: " + found
                    + (found == 1 ? " message contains" : " messages contain")
                    + " \"" + query + "\"");
        }, Key.ENTER).listenOn(search).resetFocusOnActiveElement();

        message.setWidthFull();
        Shortcuts.addShortcutListener(message, this::send, Key.ENTER)
                .listenOn(message).resetFocusOnActiveElement();

        messages.addClassName("uc-status");
        add(search, messages, message, log);
    }

    private void send() {
        String text = message.getValue().strip();
        if (text.isEmpty()) {
            log.log("Enter in message: nothing to send");
            return;
        }
        messages.add(new ListItem(text));
        message.clear();
        log.log("Enter in message: sent " + text.lines().count() + " line"
                + (text.lines().count() == 1 ? "" : "s"));
    }
}
