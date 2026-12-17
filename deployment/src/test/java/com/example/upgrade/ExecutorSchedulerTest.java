package com.example.upgrade;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** The production scheduler of the forced moves. */
class ExecutorSchedulerTest {

    @Test
    void delayIsMeasuredOnTheInjectedClock() throws InterruptedException {
        Instant clockNow = Instant.now().plus(Duration.ofHours(1));
        Upgrades.ExecutorScheduler scheduler = new Upgrades.ExecutorScheduler(
                Clock.fixed(clockNow, ZoneOffset.UTC));
        try {
            CountDownLatch ran = new CountDownLatch(1);

            // Half an hour away by the wall clock, but already due by the
            // injected one.
            scheduler.schedule(ran::countDown,
                    clockNow.minus(Duration.ofMinutes(30)));

            assertThat(ran.await(5, TimeUnit.SECONDS)).isTrue();
        } finally {
            scheduler.shutdown();
        }
    }

    @Test
    void schedulesAgainAfterAShutdown() throws InterruptedException {
        Clock clock = Clock.systemUTC();
        Upgrades.ExecutorScheduler scheduler = new Upgrades.ExecutorScheduler(
                clock);
        try {
            scheduler.schedule(() -> {
            }, clock.instant().plus(Duration.ofHours(1)));
            scheduler.shutdown();
            CountDownLatch ran = new CountDownLatch(1);

            scheduler.schedule(ran::countDown, clock.instant());

            assertThat(ran.await(5, TimeUnit.SECONDS)).isTrue();
        } finally {
            scheduler.shutdown();
        }
    }

    @Test
    void cancelledTaskLeavesTheQueue() {
        Clock clock = Clock.systemUTC();
        Upgrades.ExecutorScheduler scheduler = new Upgrades.ExecutorScheduler(
                clock);
        try {
            scheduler.schedule(() -> {
            }, clock.instant().plus(Duration.ofHours(1))).remove();

            assertThat(scheduler.queued()).isZero();
        } finally {
            scheduler.shutdown();
        }
    }
}
