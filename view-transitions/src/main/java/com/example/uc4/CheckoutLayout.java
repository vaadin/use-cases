package com.example.uc4;

import java.util.List;

import com.example.common.BuiltWith;
import com.example.views.MainLayout;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.ParentLayout;
import com.vaadin.flow.router.RouterLayout;

/**
 * Frame of the three-step checkout of UC4. It stays on screen while the user
 * moves between the steps, so it sees every navigation between them: it asks
 * for a view transition and tells the CSS which way to slide.
 */
@ParentLayout(MainLayout.class)
@StyleSheet("uc4.css")
public class CheckoutLayout extends Div
        implements RouterLayout, BeforeEnterObserver {

    static final List<Class<? extends Component>> STEPS = List.of(
            CartStepView.class, ShippingStepView.class, PaymentStepView.class);
    private static final List<String> STEP_TITLES = List.of("1. Cart",
            "2. Shipping", "3. Payment");

    private final Div page = new Div();
    private final List<Span> indicators = STEP_TITLES.stream().map(Span::new)
            .toList();
    private int currentStep = -1;

    public CheckoutLayout() {
        addClassName("uc4-layout");
        add(new H1("UC4 — Animated navigation"));
        add(new Paragraph("Go through the checkout with \"Next\" and "
                + "\"Back\", or with the browser's back and forward "
                + "buttons. Each step is its own route. Going forward "
                + "slides the new step in from the right, going back from "
                + "the left; the step bar stays put."));

        Div steps = new Div();
        steps.addClassName("uc4-steps");
        indicators.forEach(steps::add);
        page.addClassName("uc4-page");

        add(steps, page, new BuiltWith(
                "enableViewTransition() in a layout's beforeEnter + a direction attribute")
                .point("CheckoutLayout stays on screen across the steps, so its beforeEnter sees every navigation between them: links, ui.navigate() and the browser's back button.")
                .point("It calls UI.enableViewTransition() and sets data-direction to forward or back, by comparing the old and the new step.")
                .point("The CSS picks the slide by that attribute with :root:has(...). Transition types would say this directly, but the API can not set them (API-GAPS.md #1).")
                .point("Entering the checkout from another page is not animated: the layout is new then and has no previous step.")
                .java("uc4/CheckoutLayout").css("uc4.css"));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        int target = STEPS.indexOf(event.getNavigationTarget());
        // tag::transition[]
        if (currentStep >= 0 && target >= 0 && target != currentStep) {
            UI.getCurrent().enableViewTransition();
            getElement().setAttribute("data-direction",
                    target > currentStep ? "forward" : "back");
        }
        // end::transition[]
        currentStep = target;
        for (int i = 0; i < indicators.size(); i++) {
            indicators.get(i).setClassName("uc4-active", i == target);
        }
    }

    @Override
    public void showRouterLayoutContent(HasElement content) {
        page.removeAll();
        page.getElement().appendChild(content.getElement());
    }
}
