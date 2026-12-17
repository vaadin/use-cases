package com.example.upgrade.notification;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.UI;

import static org.assertj.core.api.Assertions.assertThat;

@ViewPackages
class CountdownTest extends BrowserlessTest {

    @Test
    void startsTheBrowserCountdownWithTheDeadlineMillis() {
        Instant deadline = Instant.parse("2030-01-01T00:00:00Z");
        UI ui = navigate(HomeView.class).getUI().orElseThrow();
        ui.getInternals().dumpPendingJavaScriptInvocations();

        ui.add(new Countdown(deadline));
        ui.getInternals().getStateTree().runExecutionsBeforeClientResponse();

        var invocations = ui.getInternals().dumpPendingJavaScriptInvocations();
        assertThat(invocations).singleElement().satisfies(pending -> {
            var invocation = pending.getInvocation();
            assertThat(invocation.getExpression()).isEqualTo("start(this, $0)");
            assertThat(invocation.getParameters()).first()
                    .isEqualTo(deadline.toEpochMilli());
        });
    }
}
