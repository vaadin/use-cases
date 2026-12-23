package com.example.uc6;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.ShortcutRegistration;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.Command;

/**
 * UC6 — Same keys, other panels.
 * <p>
 * Ctrl+Enter (Cmd+Enter on a Mac) means a different thing in each part of the
 * view: in the inbox it archives the top message, in the reply panel it sends
 * the reply, and anywhere else on the page it adds a quick note.
 * <p>
 * Each panel's shortcut uses {@code listenOn(panel)}, so it only gets key
 * presses from inside the panel. A shortcut stops the propagation of the key
 * press it handles, so the page-wide shortcut, which listens on the UI, does
 * not also run. All shortcuts are owned by the view: when the user navigates
 * away, they are removed with it.
 */
@Route(value = "uc6", layout = MainLayout.class)
@PageTitle("UC6 — Same keys, other panels")
@UseCaseDescription("Giving one key combination a different meaning in each panel")
@Menu(order = 6, title = "UC6 — Same keys, other panels")
@StyleSheet("uc6.css")
public class PanelShortcutsView extends VerticalLayout {

    private final UnorderedList inboxMessages = new UnorderedList();
    private final TextArea reply = new TextArea("Reply");
    private final ShortcutLog log = new ShortcutLog();

    public PanelShortcutsView() {
        addClassName("uc6-view");
        add(new H1("UC6 — Same keys, other panels"));
        add(new Paragraph("Click into the inbox and press Ctrl+Enter (Cmd+"
                + "Enter on a Mac): the top message is archived. Type a "
                + "reply and press Ctrl+Enter: the reply is sent. Click "
                + "anywhere else on the page and press Ctrl+Enter: a quick "
                + "note is added. Only one of them runs for each key press."));

        for (String subject : new String[] { "Invoice 1042", "Team lunch",
                "Build failed", "Holiday plans" }) {
            inboxMessages.add(new ListItem(subject));
        }
        Div inbox = panel("Inbox", inboxMessages);

        reply.setWidthFull();
        Div replyPanel = panel("Reply", reply);

        for (ShortcutRegistration shortcut : primaryShortcut(this::archive)) {
            shortcut.listenOn(inbox);
        }
        for (ShortcutRegistration shortcut : primaryShortcut(this::send)) {
            shortcut.listenOn(replyPanel).resetFocusOnActiveElement();
        }
        primaryShortcut(() -> log.log("Page: added a quick note"));

        Div panels = new Div(inbox, replyPanel);
        panels.addClassName("uc6-panels");
        add(panels, log);
    }

    private ShortcutRegistration[] primaryShortcut(Command command) {
        return new ShortcutRegistration[] {
                Shortcuts.addShortcutListener(this, command, Key.ENTER,
                        KeyModifier.CONTROL),
                Shortcuts.addShortcutListener(this, command, Key.ENTER,
                        KeyModifier.META) };
    }

    private static Div panel(String title, Component content) {
        Div panel = new Div(new H2(title), content);
        panel.addClassName("uc6-panel");
        panel.getElement().setAttribute("tabindex", "0");
        return panel;
    }

    private void archive() {
        if (inboxMessages.getComponentCount() == 0) {
            log.log("Inbox: nothing to archive");
            return;
        }
        Component top = inboxMessages.getComponentAt(0);
        inboxMessages.remove(top);
        log.log("Inbox: archived \"" + top.getElement().getText() + "\"");
    }

    private void send() {
        String text = reply.getValue().strip();
        if (text.isEmpty()) {
            log.log("Reply: nothing to send");
            return;
        }
        reply.clear();
        log.log("Reply: sent \"" + text + "\"");
    }
}
