package com.example.upgrade;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.router.Route;

/** A view that takes no part in upgrades, so the handler decides for it. */
@Route("plain")
@Tag("div")
public class PlainView extends Component {
}
