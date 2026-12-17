package com.example.upgrade.notification;

import java.time.Instant;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * A span whose text counts down to a deadline as {@code mm:ss}, ticking in the
 * browser without server round trips.
 * <p>
 * Stand-in for the default update notice, {@code API-GAPS.md} #6.
 */
public class Countdown extends Span {

    /**
     * @param deadline
     *            the instant the countdown reaches zero
     */
    public Countdown(Instant deadline) {
        long millis = deadline.toEpochMilli();
        // On every attach: the browser builds a new element when the notice
        // reopens.
        whenAttached(ui -> {
            getElement().executeJs(CountdownJs.class).start(millis);
            return null;
        });
    }

    @JsDefinition
    @JsDefinitionImport(from = "./countdown.ts", exports = "start")
    interface CountdownJs extends JsInvokers {

        @JsExpression("start(this, $0)")
        void start(long deadline);
    }
}
