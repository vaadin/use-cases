package com.example;

import java.util.List;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.internal.JacksonUtils;
import com.vaadin.flow.internal.nodefeature.ReturnChannelMap;
import com.vaadin.flow.internal.nodefeature.ReturnChannelRegistration;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Stands in for the browser's {@code ResizeObserver} in browserless tests,
 * which have no simulator for {@code Element#sizeSignal()} (API-GAPS.md #4).
 * <p>
 * The size signal is fed by a trigger whose action reports to the server
 * through a return channel on the element. Invoking that channel with the size
 * the browser would send updates the signal.
 */
public final class ElementSizeSimulator {

    private ElementSizeSimulator() {
    }

    /**
     * Reports that {@code component} is now {@code width} × {@code height} px.
     */
    public static void report(Component component, int width, int height) {
        ReturnChannelMap channels = component.getElement().getNode()
                .getFeature(ReturnChannelMap.class);
        ReturnChannelRegistration channel = channels.get(0);
        assertNotNull(channel, "nothing observes the size of "
                + component.getClass().getSimpleName());
        channel.invoke(JacksonUtils
                .listToJson(List.of(JacksonUtils.getMapper().createObjectNode()
                        .put("width", width).put("height", height))));
    }
}
