package com.example.upgrade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.function.SerializableConsumer;

/**
 * Keeps carried state in memory: what is saved is handed to the next load, then
 * removed.
 */
public class FakeStore implements CarriedStateStore {

    public final List<Map<String, String>> saved = new ArrayList<>();
    public Map<String, String> stored = new HashMap<>();
    int loads;
    /**
     * Runs at the start of {@link #save}, so a test can record the order of
     * what the engine does.
     */
    public Runnable onSave = () -> {
    };
    /** Makes {@link #save} throw, as a store that cannot be reached. */
    boolean failing;
    /** Makes {@link #load} throw. */
    boolean failingLoad;
    /**
     * Holds each load's callback until {@link #completeLoads()}, as a store
     * that answers after a round trip.
     */
    boolean async;

    private final List<Runnable> pendingLoads = new ArrayList<>();

    @Override
    public void save(UI ui, Map<String, String> state) {
        onSave.run();
        if (failing) {
            throw new IllegalStateException("store failure");
        }
        saved.add(Map.copyOf(state));
        stored = new HashMap<>(state);
    }

    @Override
    public void load(UI ui,
            SerializableConsumer<Map<String, String>> callback) {
        loads++;
        if (failingLoad) {
            throw new IllegalStateException("load failure");
        }
        Map<String, String> state = stored;
        stored = new HashMap<>();
        if (async) {
            pendingLoads.add(() -> callback.accept(state));
        } else {
            callback.accept(state);
        }
    }

    /**
     * Runs the callbacks of the loads held in asynchronous mode, as their
     * answers arrive.
     */
    void completeLoads() {
        List<Runnable> due = List.copyOf(pendingLoads);
        pendingLoads.clear();
        due.forEach(Runnable::run);
    }
}
