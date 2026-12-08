package com.example.uc4;

import com.example.common.UnreleasedApi;
import com.example.common.UseCaseDescription;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

/**
 * UC4 — Animated navigation.
 * <p>
 * A checkout spread over three routes: cart, shipping and payment. Moving to
 * the next step slides the new page in from the right, going back slides it in
 * from the left, and the step bar stays where it is. This works the same for
 * links, {@code ui.navigate()} and the browser's back and forward buttons,
 * because {@link CheckoutLayout} asks for the transition in its
 * {@code beforeEnter}, which runs for each of them.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/24816")
@Route(value = "uc4", layout = CheckoutLayout.class)
@PageTitle("UC4 — Cart")
@UseCaseDescription("Sliding between the steps of a multi-route checkout, forward or back")
@Menu(order = 4, title = "UC4 — Animated navigation")
public class CartStepView extends Div {

    public CartStepView() {
        HorizontalLayout links = new HorizontalLayout(
                new RouterLink("Next", ShippingStepView.class));
        add(new H2("Cart"),
                new Paragraph("Two items are waiting in your cart."),
                new UnorderedList(new ListItem("Trail backpack — € 89"),
                        new ListItem("Head torch — € 35")),
                links);
    }
}
