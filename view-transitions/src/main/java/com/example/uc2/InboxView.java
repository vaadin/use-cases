package com.example.uc2;

import java.util.List;

import com.example.MissingAPI;
import com.example.common.BuiltWith;
import com.example.common.FeatureFlag;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC2 — Add and remove items.
 * <p>
 * An inbox where new messages arrive at the top and read ones are archived.
 * Without a transition, every row below jumps when a message is inserted or
 * removed. Both actions call {@link UI#enableViewTransition()}: a new message
 * slides in from above, an archived one shrinks away, and the rows around it
 * glide up or down to close or open the gap. Every row has its own
 * {@code view-transition-name} and a shared {@code view-transition-class}, so a
 * single CSS rule animates all rows that enter or leave.
 */
@FeatureFlag("viewTransitions")
@Route(value = "uc2", layout = MainLayout.class)
@PageTitle("UC2 — Add and remove items")
@UseCaseDescription("Sliding new items in and archived items out while the rest of the list makes room")
@Menu(order = 2, title = "UC2 — Add and remove items")
@StyleSheet("uc2.css")
public class InboxView extends VerticalLayout {

    record Message(int id, String sender, String text) {
    }

    private static final List<String> SENDERS = List.of("Alice", "Bob", "Carol",
            "Dave");
    private static final List<String> TEXTS = List.of(
            "Are we still on for 3pm?", "I pushed the fix.",
            "Can you review my PR?", "Lunch on Friday?",
            "The build is green again.");

    private final Div inbox = new Div();
    private final Paragraph inboxZero = new Paragraph("Inbox zero.");
    private int received;

    public InboxView() {
        add(new H1("UC2 — Add and remove items"));
        add(new Paragraph("Receive a few messages, then archive one in the "
                + "middle. New messages slide in from the top, archived "
                + "ones shrink away, and the other rows move to make room "
                + "instead of jumping."));

        Button receive = new Button("Receive a message", e -> {
            UI.getCurrent().enableViewTransition();
            receive();
        });
        receive.addThemeVariants(ButtonVariant.PRIMARY);

        inbox.addClassName("uc2-inbox");
        inboxZero.addClassName("uc2-inbox-zero");
        for (int i = 0; i < 3; i++) {
            receive();
        }

        add(receive, inbox, inboxZero, new BuiltWith(
                "enableViewTransition() + view-transition-class")
                .point("Receiving and archiving both call UI.enableViewTransition() before changing the list.")
                .point("Every row has a unique view-transition-name, so rows that stay move to their new places.")
                .point("All rows share the view-transition-class uc2-message, so one ::view-transition-new(.uc2-message):only-child rule animates every row that appears, and one ::view-transition-old rule every row that leaves.")
                .java("uc2/InboxView").css("uc2.css"));
    }

    private void receive() {
        int id = ++received;
        Message message = new Message(id, SENDERS.get(id % SENDERS.size()),
                TEXTS.get(id % TEXTS.size()));

        Button archive = new Button("Archive");
        archive.addThemeVariants(ButtonVariant.TERTIARY);
        Div row = new Div(new Span(message.sender()), new Span(message.text()),
                archive);
        row.addClassName("uc2-message");
        MissingAPI.setViewTransitionName(row, "uc2-message-" + id);
        MissingAPI.setViewTransitionClass(row, "uc2-message");
        archive.addClickListener(e -> {
            UI.getCurrent().enableViewTransition();
            inbox.remove(row);
            inboxZero.setVisible(inbox.getComponentCount() == 0);
        });
        inbox.addComponentAsFirst(row);
        inboxZero.setVisible(false);
    }
}
