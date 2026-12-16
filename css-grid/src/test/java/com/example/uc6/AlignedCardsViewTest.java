package com.example.uc6;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.vaadin.firitin.components.cssgrid.CssGrid;
import org.vaadin.firitin.components.cssgrid.CssGrid.GridCell;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Component;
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
        assertEquals("max-content 1fr", view.list().getTemplateColumns(),
                "the label column is as wide as the longest label");
        assertEquals(3, view.list().getComponentCount());
        assertEquals(List.of("1 / -1", "1 / -1", "1 / -1"), view.list()
                .getChildren().map(card -> span(view.list(), card)).toList());
        assertEquals(List.of("1 / -1", "1 / -1", "1 / -1"),
                cards(view)
                        .map(card -> span(card,
                                card.getChildren().findFirst().orElseThrow()))
                        .toList(),
                "the title spans both columns of its card");
        assertEquals(List.of("subgrid", "subgrid", "subgrid"), columns(view));

        test(findInView(Checkbox.class).single()).click();

        assertEquals(List.of("max-content 1fr", "max-content 1fr",
                "max-content 1fr"), columns(view));
    }

    private static String span(CssGrid grid, Component item) {
        GridCell cell = grid.getCell(item);
        return cell.getColumnStart() + " / " + cell.getColumnEnd();
    }

    private static Stream<CssGrid> cards(AlignedCardsView view) {
        return view.list().getChildren().map(CssGrid.class::cast);
    }

    private static List<String> columns(AlignedCardsView view) {
        return cards(view).map(CssGrid::getTemplateColumns).toList();
    }
}
