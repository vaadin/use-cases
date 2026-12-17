package com.example.upgrade;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.router.Route;

/** A second postponing view, which also carries a value under {@link #KEY}. */
@Route("carrying")
@Tag("div")
public class CarryingView extends Component implements BeforeUpgradeObserver {

    static final String KEY = "carrying.draft";

    final List<BeforeUpgradeEvent> asked = new ArrayList<>();

    @Nullable
    PostponedUpgrade postponed;

    @Override
    public void beforeUpgrade(BeforeUpgradeEvent event) {
        asked.add(event);
        event.carry(KEY, () -> "draft");
        postponed = event.postpone();
    }

    PostponedUpgrade postponed() {
        if (postponed == null) {
            throw new AssertionError("The view was not asked");
        }
        return postponed;
    }
}
