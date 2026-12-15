package com.example.uc1;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = DashboardView.class)
class DashboardViewTest extends SpringBrowserlessTest {

    @Test
    void chartSpansTwoByTwoAndTableSpansAllColumns() {
        DashboardView view = navigate(DashboardView.class);
        assertEquals("UC1 — Dashboard tiles",
                findInView(H1.class).single().getText());

        assertEquals("10rem", view.dashboard().getMinimumColumnWidth());
        assertEquals("7rem", view.dashboard().getMinimumRowHeight());
        assertSame(view.chartTile(),
                view.dashboard().getChildren().findFirst().orElseThrow(),
                "the tiles flow around the chart, so it comes first");
        assertEquals(2, view.dashboard().getColspan(view.chartTile()));
        assertEquals(2, view.dashboard().getRowspan(view.chartTile()));
        assertTrue(view.dashboard()
                .isColspanFull(findInView(Grid.class).single()));
    }

    @SuppressWarnings("unchecked")
    @Test
    void changingTheChartSizeChangesItsSpan() {
        DashboardView view = navigate(DashboardView.class);

        test(findInView(RadioButtonGroup.class).single())
                .selectItem(DashboardView.ChartSize.WIDE.label);

        assertEquals(2, view.dashboard().getColspan(view.chartTile()));
        assertEquals(1, view.dashboard().getRowspan(view.chartTile()));
    }
}
