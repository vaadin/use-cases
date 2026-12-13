package com.example.uc4;

import com.example.home.HomeView;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.BrowserlessTestConfig;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.router.RouterLink;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the three step views of UC4 together, since the transition is asked
 * for by the layout they share.
 */
@SpringBootTest
@BrowserlessTestConfig(featureFlags = "viewTransitions")
@ViewPackages(classes = { CartStepView.class, ShippingStepView.class,
        PaymentStepView.class, HomeView.class })
class CheckoutLayoutTest extends SpringBrowserlessTest {

    @Test
    void enteringTheCheckoutFromElsewhereIsNotAnimated() {
        navigate(HomeView.class);
        takeTransitionRequest();

        navigate(CartStepView.class);

        assertTrue(
                find(H1.class).withText("UC4 — Animated navigation").exists());
        assertEquals("Cart", findInView(H2.class).single().getText());
        assertFalse(takeTransitionRequest());
    }

    @Test
    void nextSlidesForwardAndBackSlidesBack() {
        navigate(CartStepView.class);
        takeTransitionRequest();

        test(find(RouterLink.class).withText("Next").single()).click();

        assertEquals("Shipping", findInView(H2.class).single().getText());
        assertTrue(takeTransitionRequest());
        assertEquals("forward", direction());

        test(find(RouterLink.class).withText("Back").single()).click();

        assertEquals("Cart", findInView(H2.class).single().getText());
        assertTrue(takeTransitionRequest());
        assertEquals("back", direction());
    }

    @Test
    void jumpingBackSeveralStepsSlidesBack() {
        navigate(PaymentStepView.class);
        takeTransitionRequest();

        // As the browser's back button would, or a "Start over" link
        test(find(RouterLink.class).withText("Start over").single()).click();

        assertEquals("Cart", findInView(H2.class).single().getText());
        assertTrue(takeTransitionRequest());
        assertEquals("back", direction());
    }

    @Test
    void reloadingTheSameStepIsNotAnimated() {
        navigate(CartStepView.class);
        takeTransitionRequest();

        navigate(CartStepView.class);

        assertEquals("Cart", findInView(H2.class).single().getText());
        assertFalse(takeTransitionRequest());
    }

    private String direction() {
        return find(CheckoutLayout.class).single().getElement()
                .getAttribute("data-direction");
    }
}
