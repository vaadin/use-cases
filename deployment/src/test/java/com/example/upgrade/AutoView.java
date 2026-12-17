package com.example.upgrade;

import java.util.ArrayList;
import java.util.List;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.router.Route;

/** A view that is asked and lets its user be moved at once. */
@Route("auto")
@Tag("div")
public class AutoView extends Component implements BeforeUpgradeObserver {

    final List<BeforeUpgradeEvent> asked = new ArrayList<>();

    @Override
    public void beforeUpgrade(BeforeUpgradeEvent event) {
        asked.add(event);
    }
}
