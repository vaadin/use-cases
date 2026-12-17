package com.example.upgrade;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import com.vaadin.flow.shared.Registration;

/**
 * A scheduler and clock driven by the test: time moves only on
 * {@link #advance}, and due tasks run only on {@link #runDue}, on the calling
 * thread. The clock starts at the real current time, so it agrees with the
 * heartbeat timestamps Flow gives new UIs.
 */
class ManualScheduler implements Upgrades.Scheduler {

    private final List<Task> tasks = new ArrayList<>();
    private Instant now = Instant.now();

    private final Clock clock = new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    };

    @Override
    public Registration schedule(Runnable task, Instant at) {
        Task scheduled = new Task(task, at);
        tasks.add(scheduled);
        return () -> scheduled.cancelled = true;
    }

    Clock clock() {
        return clock;
    }

    Instant now() {
        return now;
    }

    void advance(Duration duration) {
        now = now.plus(duration);
    }

    /** Runs every task that is due and not cancelled. */
    void runDue() {
        run(false);
    }

    /**
     * Runs every due task, cancelled or not: a task the scheduler thread had
     * already started when it was cancelled, which
     * {@code ScheduledFuture.cancel(false)} does not stop.
     */
    void runDueRacingCancellation() {
        run(true);
    }

    /** Tasks neither run nor cancelled. */
    int pending() {
        return (int) tasks.stream().filter(t -> !t.cancelled).count();
    }

    private void run(boolean evenCancelled) {
        List<Task> due = tasks.stream().filter(t -> !t.at.isAfter(now))
                .toList();
        tasks.removeAll(due);
        due.stream().filter(t -> evenCancelled || !t.cancelled)
                .forEach(t -> t.task.run());
    }

    private static final class Task {
        final Runnable task;
        final Instant at;
        boolean cancelled;

        Task(Runnable task, Instant at) {
            this.task = task;
            this.at = at;
        }
    }
}
