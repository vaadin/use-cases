package com.example.uc6;

import com.example.cssgrid.GridLayout;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = AlignedCardsView.class)
class AlignedCardsViewTest extends SpringBrowserlessTest {

    @Test
    void cardsShareTheOuterColumnsUntilSubgridIsTurnedOff() {
        AlignedCardsView view = navigate(AlignedCardsView.class);
        assertEquals("UC6 — Labels aligned across cards",
                findInView(H1.class).single().getText());
        assertEquals("max-content 1fr", view.list().getColumns());
        assertEquals(3, view.list().getComponentCount());
        view.list().getChildren().forEach(card -> {
            assertEquals("subgrid", ((GridLayout) card).getColumns());
            assertEquals("1 / -1", card.getStyle().get("grid-column"));
        });

        test(findInView(Checkbox.class).single()).click();

        view.list().getChildren()
                .forEach(card -> assertEquals("max-content 1fr",
                        ((GridLayout) card).getColumns()));
    }
}
