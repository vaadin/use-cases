package com.example.upgrade;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.router.Route;

/**
 * A view that, when asked, sends its user to {@link PostponingView} without
 * postponing.
 */
@Route("navigating")
@Tag("div")
public class NavigatingView extends Component implements BeforeUpgradeObserver {

    @Override
    public void beforeUpgrade(BeforeUpgradeEvent event) {
        event.getUI().navigate(PostponingView.class);
    }
}
