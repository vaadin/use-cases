package com.example.print;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.shared.Registration;

/**
 * Server-side notification of the browser's print lifecycle.
 * <p>
 * The browser fires {@code beforeprint} and {@code afterprint} on
 * {@code window}, and Flow's {@code Element} API can only listen on elements,
 * so there is no way to hear them without writing JavaScript. This invisible
 * component does that once and turns the two events into ordinary server-side
 * listeners: add it to a view and an application can log that a document was
 * printed, or record who printed it and when.
 * <p>
 * What these listeners cannot do is change what ends up on paper. The browser
 * paginates synchronously right after {@code beforeprint}, so by the time the
 * round trip reaches the server the page has already been laid out, and any
 * change a listener makes to the UI only shows up on screen. Hiding or swapping
 * components for print takes a print stylesheet, or a {@link PrintTrigger},
 * whose actions run in the browser itself, inside the event.
 * <p>
 * The listeners are registered against an {@code AbortController} kept in
 * {@code print-listeners.ts} under this component's own key, and cancelled when
 * it is detached, so that navigating away really removes them — a plain
 * {@code window.addEventListener} in {@code onAttach} leaks one listener per
 * visit for the lifetime of the single-page application.
 * <p>
 * Note what the events can and cannot tell you: {@code afterprint} fires when
 * the print dialog closes, whether the user printed, saved a PDF or cancelled.
 * The browser exposes no outcome, so neither does this class.
 */
public class PrintEvents extends Div {

    private final String key = "print-events-" + UUID.randomUUID();

    private final List<Runnable> beforePrintListeners = new ArrayList<>();
    private final List<Runnable> afterPrintListeners = new ArrayList<>();

    public PrintEvents() {
        // Not rendered on screen, and never on paper either.
        addClassName("no-print");
        getStyle().set("display", "none");
    }

    /**
     * Adds a listener notified when the browser is about to paginate the
     * document.
     * <p>
     * The listener runs on the server after the browser has already laid out
     * the printed pages, so changes it makes to the UI do not affect what is
     * printed; see the class documentation.
     *
     * @param listener
     *            the listener to add
     * @return a registration for removing the listener
     */
    public Registration addBeforePrintListener(Runnable listener) {
        beforePrintListeners.add(listener);
        return () -> beforePrintListeners.remove(listener);
    }

    /**
     * Adds a listener notified when the print dialog has closed, whatever the
     * user chose to do with it.
     *
     * @param listener
     *            the listener to add
     * @return a registration for removing the listener
     */
    public Registration addAfterPrintListener(Runnable listener) {
        afterPrintListeners.add(listener);
        return () -> afterPrintListeners.remove(listener);
    }

    /**
     * Invoked from the browser; public only because {@code $server} needs it.
     */
    @ClientCallable
    public void beforePrint() {
        List.copyOf(beforePrintListeners).forEach(Runnable::run);
    }

    /**
     * Invoked from the browser; public only because {@code $server} needs it.
     */
    @ClientCallable
    public void afterPrint() {
        List.copyOf(afterPrintListeners).forEach(Runnable::run);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        getElement().executeJs(PrintEventsJs.class).listen(key);
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        // Through the page: JavaScript scheduled on an element that is being
        // detached never reaches the browser.
        detachEvent.getUI().getPage().executeJs(PrintListenersJs.class)
                .abort(key);
        super.onDetach(detachEvent);
    }

    @JsDefinition
    @JsDefinitionImport(from = "./print-listeners.ts", exports = "listenerSignal")
    interface PrintEventsJs extends JsInvokers {

        @JsExpression("""
                const signal = listenerSignal($0);
                window.addEventListener('beforeprint',
                        () => this.$server.beforePrint(), { signal });
                window.addEventListener('afterprint',
                        () => this.$server.afterPrint(), { signal });
                """)
        void listen(String key);
    }

    @JsDefinition
    @JsDefinitionImport(from = "./print-listeners.ts", exports = "abortListeners")
    interface PrintListenersJs extends JsInvokers {

        @JsExpression("abortListeners($0)")
        void abort(String key);
    }
}
