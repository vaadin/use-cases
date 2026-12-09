package com.example.views;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;

/**
 * A short list of what the server saw, newest first, so the reader can tell
 * which shortcut ran and which did not.
 */
public class ShortcutLog extends Div {

    private static final int MAX_ENTRIES = 8;
    private static final DateTimeFormatter TIME = DateTimeFormatter
            .ofPattern("HH:mm:ss");

    private final Div entries = new Div();
    private final Span empty = new Span("Nothing yet.");

    public ShortcutLog() {
        addClassName("uc-log");
        entries.addClassName("uc-log-entries");
        empty.addClassName("uc-log-empty");
        add(new H2("What the server saw"), empty, entries);
    }

    /**
     * Adds an entry at the top of the log.
     *
     * @param message
     *            what happened, e.g. "Ctrl+S: saved 12 characters"
     */
    public void log(String message) {
        empty.setVisible(false);
        Span time = new Span(LocalTime.now().format(TIME));
        time.addClassName("uc-log-time");
        Span text = new Span(message);
        text.addClassName("uc-log-message");
        Div entry = new Div(time, text);
        entry.addClassName("uc-log-entry");
        entries.addComponentAsFirst(entry);
        if (entries.getComponentCount() > MAX_ENTRIES) {
            entries.remove(entries.getComponentAt(MAX_ENTRIES));
        }
    }

    /**
     * Gets the messages in the log, newest first.
     *
     * @return the messages, without their times
     */
    public List<String> getMessages() {
        return entries.getChildren().map(
                entry -> ((Div) entry).getComponentAt(1).getElement().getText())
                .toList();
    }
}
