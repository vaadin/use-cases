package com.example.upgrade.notification;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

import com.example.upgrade.AfterUpgradeEvent;
import com.example.upgrade.BeforeUpgradeEvent;
import com.example.upgrade.UpgradeHandler;
import com.example.upgrade.UpgradeType;

import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.Notification.Position;

/**
 * The default app-wide handler: postpones every upgrade and shows an
 * {@link UpgradeNotification} with "Reload now" and "Later", takes it down when
 * the postponement is discarded, and tells the user on arrival that the
 * application was updated. Once a user chose "Later" for a version in a UI,
 * asking again about that version shows only the reminder button.
 * <p>
 * One instance serves all UIs, so what it remembers per UI is kept on the UI.
 * <p>
 * Stand-in for the default update notice, {@code API-GAPS.md} #6.
 */
public class NotifyingUpgradeHandler implements UpgradeHandler {

    /** Shown on arrival after the user chose to reload. */
    public static final String UPDATED = "The application was updated.";

    /** Shown on arrival after a move the user did not ask for. */
    public static final String UPDATED_FORCED = "The application was updated and this page was reloaded.";

    @Override
    public void beforeUpgrade(BeforeUpgradeEvent event) {
        var ui = event.getUI();
        var upgrade = event.getUpgrade();
        var postponed = event.postpone();
        var notification = new UpgradeNotification(upgrade, postponed::proceed);
        postponed.addDiscardListener(notification::dismiss);
        var postponedVersions = postponedVersions(ui);
        // A close that is not a dismissal is the user choosing "Later".
        notification.addOpenedChangeListener(e -> {
            if (!e.isOpened() && !notification.isDismissed()) {
                postponedVersions.add(upgrade.version());
            }
        });
        if (postponedVersions.contains(upgrade.version())) {
            notification.remindOnly(ui);
        } else {
            notification.open();
        }
    }

    @Override
    public void afterUpgrade(AfterUpgradeEvent event) {
        String text = event.getType() == UpgradeType.FORCED ? UPDATED_FORCED
                : UPDATED;
        Notification.show(text, 5000, Position.BOTTOM_START);
    }

    private static Set<String> postponedVersions(UI ui) {
        var versions = ComponentUtil.getData(ui, PostponedVersions.class);
        if (versions == null) {
            versions = new PostponedVersions();
            ComponentUtil.setData(ui, PostponedVersions.class, versions);
        }
        return versions.versions;
    }

    /** The versions the user chose "Later" for in one UI, kept on the UI. */
    private static final class PostponedVersions implements Serializable {
        final Set<String> versions = new HashSet<>();
    }
}
