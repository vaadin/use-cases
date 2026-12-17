package com.example.simulation;

import java.time.Clock;

import com.example.upgrade.BrowserCarriedStateStore;
import com.example.upgrade.CarriedStateStore;
import com.example.upgrade.UpgradeHandler;
import com.example.upgrade.UpgradeRouting;
import com.example.upgrade.Upgrades;
import com.example.upgrade.notification.NotifyingUpgradeHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the {@link Upgrades} engine for this app: simulated announcements, a
 * move that restarts the session, carried state in the browser, and the default
 * notice unless the application provides its own {@link UpgradeHandler}. Vaadin
 * picks the engine up as a service init listener.
 * <p>
 * Stand-in for the wiring Vaadin's Spring integration would do,
 * {@code API-GAPS.md} #8.
 */
@Configuration(proxyBeanMethods = false)
class SimulationConfiguration {

    @Bean
    SimulatedAnnouncements simulatedAnnouncements() {
        return new SimulatedAnnouncements(Clock.systemUTC());
    }

    @Bean
    UpgradeRouting upgradeRouting() {
        return new SessionRestartRouting();
    }

    @Bean
    SessionRestartFilter sessionRestartFilter() {
        return new SessionRestartFilter();
    }

    @Bean
    CarriedStateStore carriedStateStore() {
        return new BrowserCarriedStateStore();
    }

    @Bean
    Upgrades upgrades(SimulatedAnnouncements announcements,
            UpgradeRouting routing, CarriedStateStore store,
            ObjectProvider<UpgradeHandler> handler) {
        return new Upgrades(announcements, routing, store,
                handler.getIfAvailable(NotifyingUpgradeHandler::new));
    }
}
