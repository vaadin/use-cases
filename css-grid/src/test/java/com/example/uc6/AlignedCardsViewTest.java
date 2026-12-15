package com.example.uc6;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = AlignedCardsView.class)
class AlignedCardsViewTest extends SpringBrowserlessTest {

    @Test
    void cardsShareTheOuterColumnsUntilSubgridIsTurnedOff() {
        AlignedCardsView view = navigate(AlignedCardsView.class);
        assertEquals("UC6 — Labels aligned across cards",
                findInView(H1.class).single().getText());
        assertEquals(2, view.list().getColumns());
        assertEquals(0, view.list().getColumnFlexGrow(0),
                "the label column is as wide as the longest label");
        assertEquals(3, view.list().getComponentCount());
        view.list().getChildren()
                .forEach(card -> assertTrue(view.list().isColspanFull(card)));
        // uc6.css gives the cards subgrid columns under this class name.
        assertTrue(view.list().hasClassName("uc6-subgrid"));

        test(findInView(Checkbox.class).single()).click();

        assertFalse(view.list().hasClassName("uc6-subgrid"));
    }
}
