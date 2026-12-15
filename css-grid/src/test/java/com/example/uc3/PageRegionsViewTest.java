package com.example.uc3;

import java.util.Comparator;
import java.util.stream.Collectors;

import com.example.ElementSizeSimulator;
import com.example.cssgrid.GridLayout;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = PageRegionsView.class)
class PageRegionsViewTest extends SpringBrowserlessTest {

    @Test
    void layoutFollowsTheReportedWidthOfThePage() {
        PageRegionsView view = navigate(PageRegionsView.class);
        assertEquals("UC3 — Page regions by width",
                findInView(H1.class).single().getText());

        // Until the browser reports a size, the width counts as 0.
        assertEquals("Page is 0 px wide · layout: narrow", status());
        assertEquals(1, view.page().getColumns());
        assertEquals(
                "header 0/0 · main 0/1 · nav 0/2 · aside 0/3 · " + "footer 0/4",
                cells(view));

        ElementSizeSimulator.report(view.page(), 1000, 600);
        assertEquals("Page is 1000 px wide · layout: wide", status());
        assertEquals(3, view.page().getColumns());
        assertEquals("header full/0 · nav 0/1 · main 1/1 · aside 2/1 · "
                + "footer full/2", cells(view));

        ElementSizeSimulator.report(view.page(), 700, 600);
        assertEquals("Page is 700 px wide · layout: medium", status());
        assertEquals(2, view.page().getColumns());
        assertEquals("header full/0 · nav 0/1+2 · main 1/1 · aside 1/2 · "
                + "footer full/3", cells(view));

        ElementSizeSimulator.report(view.page(), 599, 600);
        assertEquals("Page is 599 px wide · layout: narrow", status());
        assertEquals("minmax(0, 1fr)",
                view.page().getStyle().get("grid-template-columns"),
                "the narrow layout drops the fixed width of the nav column");
        assertEquals(
                "header 0/0 · main 0/1 · nav 0/2 · aside 0/3 · " + "footer 0/4",
                cells(view));
    }

    /** Each region as {@code name column/row}, in row order. */
    private String cells(PageRegionsView view) {
        GridLayout page = view.page();
        return page.getChildren()
                .sorted(Comparator
                        .comparing((Component region) -> page.getRow(region))
                        .thenComparing(region -> page.isColspanFull(region) ? -1
                                : page.getColumn(region)))
                .map(region -> region.getClassNames().stream()
                        .filter(name -> !name.equals("uc3-region")).findFirst()
                        .orElseThrow().substring(4)
                        + " "
                        + (page.isColspanFull(region) ? "full"
                                : page.getColumn(region))
                        + "/" + page.getRow(region)
                        + (page.getRowspan(region) == 1 ? ""
                                : "+" + page.getRowspan(region)))
                .collect(Collectors.joining(" · "));
    }

    @SuppressWarnings("unchecked")
    @Test
    void frameWidthLimitsThePage() {
        PageRegionsView view = navigate(PageRegionsView.class);

        test(findInView(RadioButtonGroup.class).single()).selectItem("400 px");

        assertEquals("400px", view.page().getMaxWidth());
    }

    private String status() {
        return findInView(Span.class).withClassName("uc3-status").single()
                .getText();
    }
}
