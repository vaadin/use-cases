package com.example.uc1;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import com.example.common.UseCaseDescription;
import com.example.simulation.SimulatedAnnouncements;
import com.example.simulation.SimulatedUpdate;
import com.example.views.MainLayout;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;

/**
 * UC1 — No custom configuration.
 * <p>
 * The view has no code for updates. When an update is announced, the
 * application-wide default asks for it: a notice with "Reload now" and "Later",
 * a reload at the deadline, and a message on arrival. The reload opens the same
 * route in a new session, so the note typed into the field is gone: nothing is
 * kept unless a view keeps it.
 * <p>
 * The API is a stand-in that lives in {@code com.example.upgrade}, see
 * {@code API-GAPS.md}.
 */
@Route(value = "uc1", layout = MainLayout.class)
@PageTitle("UC1 — No custom configuration")
@UseCaseDescription("Telling users about an update and reloading the page, with no code in the view")
@Menu(order = 1, title = "UC1 — No custom configuration")
@StyleSheet("uc1.css")
public class NoConfigurationView extends VerticalLayout {

    private static final DateTimeFormatter TIME = DateTimeFormatter
            .ofPattern("HH:mm:ss").withZone(ZoneOffset.UTC);

    public NoConfigurationView(SimulatedAnnouncements announcements) {
        addClassName("uc1-view");
        add(new H1("UC1 — No custom configuration"));
        add(new Paragraph("This view has no code for updates. Announce an "
                + "update below: a notice appears, and the page reloads when "
                + "you choose \"Reload now\" or when the deadline passes. "
                + "After the reload you are on the same view, in a new server "
                + "session, and a message says that the application was "
                + "updated."));

        Span session = new Span(sessionText(
                VaadinSession.getCurrent().getSession().getCreationTime()));
        session.setId("session-started");
        session.addClassName("uc1-session");
        add(session);

        TextField note = new TextField("A note");
        note.setId("note");
        note.setHelperText("What you type here is lost at the reload: this "
                + "view saves nothing.");
        note.addClassName("uc1-note");
        add(note);

        add(new SimulatedUpdate(announcements));
    }

    /** The line that changes when the reload has started a new session. */
    static String sessionText(long startedAtMillis) {
        return "Your server session started at "
                + TIME.format(Instant.ofEpochMilli(startedAtMillis)) + " UTC.";
    }
}
