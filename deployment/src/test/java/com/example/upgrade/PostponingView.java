package com.example.upgrade;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.router.Route;

/**
 * A view that keeps its user on the old version and exposes the postponement
 * for the test to proceed.
 */
@Route("postponing")
@Tag("div")
public class PostponingView extends Component implements BeforeUpgradeObserver {

    final List<BeforeUpgradeEvent> asked = new ArrayList<>();

    @Nullable
    PostponedUpgrade postponed;

    @Override
    public void beforeUpgrade(BeforeUpgradeEvent event) {
        asked.add(event);
        postponed = event.postpone();
    }

    PostponedUpgrade postponed() {
        if (postponed == null) {
            throw new AssertionError("The view was not asked");
        }
        return postponed;
    }
}
