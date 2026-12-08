package com.example.uc4;

import com.example.common.UnreleasedApi;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

/**
 * The second step of the UC4 checkout.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/24816")
@Route(value = "uc4/shipping", layout = CheckoutLayout.class)
@PageTitle("UC4 — Shipping")
public class ShippingStepView extends Div {

    public ShippingStepView() {
        HorizontalLayout links = new HorizontalLayout(
                new RouterLink("Back", CartStepView.class),
                new RouterLink("Next", PaymentStepView.class));
        add(new H2("Shipping"), new Paragraph("Where should we send them?"),
                new UnorderedList(new ListItem("Standard delivery, 3–5 days"),
                        new ListItem("Pick up at a store")),
                links);
    }
}
