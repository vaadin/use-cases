package com.example.upgrade;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.router.Route;

/**
 * A view that is told about an arrival and reads a {@link Draft} carried under
 * {@link #KEY}.
 */
@Route("arrival")
@Tag("div")
public class ArrivalView extends Component implements AfterUpgradeObserver {

    static final String KEY = "arrival.draft";

    final List<AfterUpgradeEvent> arrivals = new ArrayList<>();
    final List<Optional<Draft>> drafts = new ArrayList<>();

    @Override
    public void afterUpgrade(AfterUpgradeEvent event) {
        arrivals.add(event);
        drafts.add(event.carried(KEY, Draft.class));
    }

    /** What the view carries. */
    record Draft(String title, String notes) {
    }
}
