package com.example.upgrade;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinRequest;

/** Records the moves instead of reloading the browser. */
public class FakeRouting implements UpgradeRouting {

    public final List<UpgradeType> leaves = new ArrayList<>();
    public final List<UI> left = new ArrayList<>();
    public final List<UI> arrived = new ArrayList<>();

    @Nullable
    public UpgradeType arrival;
    /**
     * Runs at the start of {@link #leave}, so a test can check what had
     * happened before the browser was told.
     */
    public Consumer<UpgradeType> onLeave = type -> {
    };
    /** Runs at the start of {@link #arrived}. */
    public Runnable onArrived = () -> {
    };
    /**
     * Makes {@link #arrival} throw, as routing that cannot read the request.
     */
    public boolean failingArrival;

    @Override
    public void leave(UI ui, UpgradeType type) {
        onLeave.accept(type);
        leaves.add(type);
        left.add(ui);
    }

    @Override
    public Optional<UpgradeType> arrival(VaadinRequest request) {
        if (failingArrival) {
            throw new IllegalStateException("arrival failure");
        }
        return Optional.ofNullable(arrival);
    }

    @Override
    public void arrived(UI ui) {
        onArrived.run();
        arrived.add(ui);
    }
}
