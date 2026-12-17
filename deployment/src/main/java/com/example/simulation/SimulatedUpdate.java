package com.example.simulation;

import java.time.Duration;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.signals.Signal;

/**
 * The controls that stand for the deploy tool: they announce an update that
 * nobody deployed, to the tabs of the visitor's own session. Every use case
 * shows them in an area of their own, apart from the example.
 */
public class SimulatedUpdate extends Section {

    /** How long a tab may postpone the move in the simulation. */
    public static final Duration DEADLINE = Duration.ofSeconds(30);

    public SimulatedUpdate(SimulatedAnnouncements announcements) {
        addClassName("simulated-update");
        add(new H2("Simulate an update"));
        add(new Paragraph("Nothing is deployed here. The buttons announce an "
                + "update to the tabs of your own browser session only. The "
                + "reload then starts a new server session, as if the page "
                + "had moved to a new version."));

        Button withDeadline = new Button("Announce an update, deadline in "
                + DEADLINE.toSeconds() + " seconds",
                e -> announce(announcements, DEADLINE));
        withDeadline.setId("announce-with-deadline");
        Button withoutDeadline = new Button(
                "Announce an update without a deadline",
                e -> announce(announcements, null));
        withoutDeadline.setId("announce-without-deadline");
        FlexLayout buttons = new FlexLayout(withDeadline, withoutDeadline);
        buttons.addClassName("simulated-update-buttons");
        add(buttons);

        Span count = new Span();
        count.setId("active-tabs");
        count.bindText(Signal.computed(() -> "Open tabs on this server, for "
                + "all visitors: " + announcements.activeUis().get()
                + ". A deploy tool stops the old version when its number "
                + "reaches zero."));
        add(count);
    }

    private static void announce(SimulatedAnnouncements announcements,
            @Nullable Duration deadlineIn) {
        announcements.announce(UI.getCurrent().getSession(), deadlineIn);
    }
}
