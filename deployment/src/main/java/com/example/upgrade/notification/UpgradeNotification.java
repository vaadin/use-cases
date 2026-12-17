package com.example.upgrade.notification;

import java.time.Instant;

import com.example.upgrade.Upgrade;
import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.card.CardVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

/**
 * Tells the user an update is available and lets them reload now or later.
 * Choosing "Later" leaves a small reminder button in the corner that counts
 * down to the deadline and reopens the notification.
 * <p>
 * Stand-in for the default update notice, {@code API-GAPS.md} #6. It is plain
 * on purpose: the designed notice is a later step.
 */
public class UpgradeNotification extends Notification {

    private final @Nullable Instant deadline;
    private @Nullable UI ui;
    private @Nullable Button reminder;
    private boolean dismissed;

    /**
     * @param upgrade
     *            the update the notice is about
     * @param onReload
     *            run when the user chooses "Reload now"
     */
    public UpgradeNotification(Upgrade upgrade, Runnable onReload) {
        this.deadline = upgrade.deadline();
        setPosition(Position.BOTTOM_END);
        setDuration(0);
        addThemeVariants(NotificationVariant.INFO);

        var message = new Div(new Text(
                "A new version of this application is ready. Reload the page to use it."));
        if (deadline != null) {
            var countdown = new Countdown(deadline);
            countdown.setId("update-countdown");
            message.add(new Text(" The page reloads by itself in "), countdown,
                    new Text("."));
        }

        var reload = new Button("Reload now", e -> onReload.run());
        reload.setId("update-now");
        reload.addThemeVariants(ButtonVariant.PRIMARY);
        var later = new Button("Later", e -> close());
        later.setId("update-later");
        later.addThemeVariants(ButtonVariant.TERTIARY);

        var card = new Card();
        card.addThemeVariants(CardVariant.HORIZONTAL);
        card.getThemeNames().add("footer-end");
        card.getThemeNames().add("no-frame");
        card.setMedia(VaadinIcon.ARROW_CIRCLE_UP.create());
        var title = new Div("Update available");
        title.setId("update-title");
        card.setTitle(title);
        card.add(message);
        card.addToFooter(reload, later);
        add(card);

        addAttachListener(e -> ui = e.getUI());
        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                removeReminder();
            } else {
                showReminder();
            }
        });
    }

    /**
     * Closes the notification for good, without leaving a reminder: a newer
     * announcement supersedes it.
     */
    void dismiss() {
        dismissed = true;
        close();
        removeReminder();
    }

    /**
     * Whether {@link #dismiss()} was called, as opposed to the user closing the
     * notification.
     */
    boolean isDismissed() {
        return dismissed;
    }

    /**
     * Skips the notification and leaves only the reminder button in
     * {@code owner}, as after "Later".
     */
    void remindOnly(UI owner) {
        ui = owner;
        showReminder();
    }

    private void showReminder() {
        if (dismissed || ui == null || reminder != null) {
            return;
        }
        var button = new Button("Update", e -> open());
        button.setId("update-reminder");
        button.addClassName("update-reminder");
        button.addThemeVariants(ButtonVariant.PRIMARY);
        if (deadline != null) {
            button.setSuffixComponent(new Countdown(deadline));
        }
        ui.add(button);
        reminder = button;
    }

    private void removeReminder() {
        if (reminder != null) {
            reminder.removeFromParent();
            reminder = null;
        }
    }
}
