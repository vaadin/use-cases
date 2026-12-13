package com.example.print;

import java.util.List;

import com.example.uc1.PrintCurrentViewView;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.js.JsCall;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = PrintCurrentViewView.class)
class PrintEventsTest extends SpringBrowserlessTest {

    @Test
    void detachingRemovesTheWindowListenersItAdded() {
        PrintEvents events = new PrintEvents();
        UI.getCurrent().add(events);
        List<List<Object>> listened = arguments(
                getExecutedJavaScript().getCalls(
                        PrintEvents.PrintEventsJs.class, js -> js.listen("")));
        assertEquals(1, listened.size());

        UI.getCurrent().remove(events);

        assertEquals(listened,
                arguments(getExecutedJavaScript().getCalls(
                        PrintEvents.PrintListenersJs.class,
                        js -> js.abort(""))),
                "Detaching must abort the window listeners it registered, or "
                        + "every visit leaks another beforeprint/afterprint "
                        + "pair");
    }

    private static List<List<Object>> arguments(List<JsCall> calls) {
        return calls.stream().map(JsCall::arguments).toList();
    }
}
