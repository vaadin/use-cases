package com.example.upgrade;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.shared.SharedValueSignal;

/**
 * Announcements set by the test, recording every active count it is told about.
 * The pending upgrade is a shared signal, so UIs of different sessions can
 * watch it, as they watch the one a deployment announces.
 */
public class FakeAnnouncements implements UpgradeAnnouncements {

    public final SharedValueSignal<Upgrade> pending = new SharedValueSignal<>(
            Upgrade.class);
    public final List<Integer> counts = new ArrayList<>();
    /**
     * Runs on every count change, so a test can record the order of what the
     * engine does.
     */
    public IntConsumer onChange = count -> {
    };

    @Override
    public Signal<@Nullable Upgrade> pending() {
        return pending;
    }

    @Override
    public void activeUisChanged(int count) {
        onChange.accept(count);
        counts.add(count);
    }

    int lastCount() {
        return counts.getLast();
    }
}
