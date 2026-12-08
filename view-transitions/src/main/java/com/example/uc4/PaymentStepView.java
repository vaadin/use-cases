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
 * The last step of the UC4 checkout.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/24816")
@Route(value = "uc4/payment", layout = CheckoutLayout.class)
@PageTitle("UC4 — Payment")
public class PaymentStepView extends Div {

    public PaymentStepView() {
        HorizontalLayout links = new HorizontalLayout(
                new RouterLink("Back", ShippingStepView.class),
                new RouterLink("Start over", CartStepView.class));
        add(new H2("Payment"), new Paragraph("How would you like to pay?"),
                new UnorderedList(new ListItem("Card ending in 4242"),
                        new ListItem("Invoice, due in 14 days")),
                links);
    }
}
