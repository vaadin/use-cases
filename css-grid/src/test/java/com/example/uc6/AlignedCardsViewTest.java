package com.example.uc6;

import java.util.List;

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
        assertEquals("max-content 1fr",
                view.list().getStyle().get("grid-template-columns"),
                "the label column is as wide as the longest label");
        assertEquals(3, view.list().getComponentCount());
        assertEquals(List.of("1 / -1", "1 / -1", "1 / -1"),
                view.list().getChildren()
                        .map(card -> card.getStyle().get("grid-column"))
                        .toList());
        assertEquals(List.of("1 / -1", "1 / -1", "1 / -1"),
                view.list().getChildren()
                        .map(card -> card.getChildren().findFirst()
                                .orElseThrow().getStyle().get("grid-column"))
                        .toList(),
                "the title spans both columns of its card");
        assertEquals(List.of("subgrid", "subgrid", "subgrid"), columns(view));

        test(findInView(Checkbox.class).single()).click();

        assertEquals(List.of("max-content 1fr", "max-content 1fr",
                "max-content 1fr"), columns(view));
    }

    private static List<String> columns(AlignedCardsView view) {
        return view.list().getChildren()
                .map(card -> card.getStyle().get("grid-template-columns"))
                .toList();
    }
}
