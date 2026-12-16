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

@SpringBootTest
@ViewPackages(classes = DashboardView.class)
class DashboardViewTest extends SpringBrowserlessTest {

    @Test
    void chartSpansTwoByTwoAndTableSpansAllColumns() {
        DashboardView view = navigate(DashboardView.class);
        assertEquals("UC1 — Dashboard tiles",
                findInView(H1.class).single().getText());

        assertEquals("repeat(auto-fill, minmax(min(100%, 10rem), 1fr))",
                view.dashboard().getColumns());
        assertEquals("minmax(7rem, auto)", view.dashboard().getAutoRows());
        assertSame(view.chartTile(),
                view.dashboard().getChildren().findFirst().orElseThrow(),
                "the tiles flow around the chart, so it comes first");
        assertEquals("span 2", chartStyle("grid-column", view));
        assertEquals("span 2", chartStyle("grid-row", view));
        assertEquals("1 / -1",
                findInView(Grid.class).single().getStyle().get("grid-column"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void changingTheChartSizeChangesItsSpan() {
        DashboardView view = navigate(DashboardView.class);

        test(findInView(RadioButtonGroup.class).single())
                .selectItem(DashboardView.ChartSize.WIDE.label);

        assertEquals("span 2", chartStyle("grid-column", view));
        assertEquals("span 1", chartStyle("grid-row", view));
    }

    private static String chartStyle(String property, DashboardView view) {
        return view.chartTile().getStyle().get(property);
    }
}
