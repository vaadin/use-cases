package com.example.uc3;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.NativeButton;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = ProductDetailView.class)
class ProductDetailViewTest extends SpringBrowserlessTest {

    @Test
    void openingACardShowsItsDetailsUnderTheCardsNames() {
        ProductDetailView view = navigate(ProductDetailView.class);
        assertEquals("UC3 — Expand a card",
                findInView(H1.class).single().getText());
        takeTransitionRequest();

        test(card("Sleeping bag")).click();

        assertTrue(takeTransitionRequest());
        // Taken out of the page, not hidden (API-GAPS.md #10)
        assertFalse(inPage(view, "uc3-catalogue"));
        assertTrue(inPage(view, "uc3-detail"));
        H2 heading = find(H2.class).withText("Sleeping bag").single();
        assertEquals("uc3-name-3",
                heading.getStyle().get("view-transition-name"));
        assertEquals(List.of("uc3-picture-3"), pictureNames());
    }

    @Test
    void closingTheDetailsShowsTheCatalogueAgain() {
        ProductDetailView view = navigate(ProductDetailView.class);
        test(card("Camp stove")).click();
        takeTransitionRequest();

        test(find(Button.class).withText("Back to the catalogue").single())
                .click();

        assertTrue(takeTransitionRequest());
        assertTrue(inPage(view, "uc3-catalogue"));
        assertFalse(inPage(view, "uc3-detail"));
        // The panel's picture is gone, so no name is on two elements
        assertEquals(List.of("uc3-picture-1", "uc3-picture-2", "uc3-picture-3",
                "uc3-picture-4"), pictureNames());
    }

    private NativeButton card(String name) {
        return find(NativeButton.class).withClassName("uc3-card").withCondition(
                card -> card.getElement().getTextRecursively().contains(name))
                .single();
    }

    private static boolean inPage(ProductDetailView view, String className) {
        return view.getChildren().anyMatch(child -> child instanceof Div div
                && div.hasClassName(className));
    }

    private List<String> pictureNames() {
        return find(Div.class).withClassName("uc3-picture").all().stream()
                .map(p -> p.getStyle().get("view-transition-name")).toList();
    }
}
