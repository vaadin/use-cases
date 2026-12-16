package com.example.uc3;

import java.util.List;

import com.example.ElementSizeSimulator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.html.Div;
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
        assertLayout(view, "minmax(0, 1fr)",
                "\"header\" \"main\" \"nav\" \"aside\" \"footer\"");
        for (String area : List.of("header", "nav", "main", "aside",
                "footer")) {
            assertEquals(area,
                    view.page()
                            .getCell(findInView(Div.class)
                                    .withClassName("uc3-" + area).single())
                            .getArea());
        }

        ElementSizeSimulator.report(view.page(), 1000, 600);
        assertEquals("Page is 1000 px wide · layout: wide", status());
        assertLayout(view, "10rem minmax(0, 1fr) 12rem",
                "\"header header header\" \"nav main aside\" "
                        + "\"footer footer footer\"");

        ElementSizeSimulator.report(view.page(), 700, 600);
        assertEquals("Page is 700 px wide · layout: medium", status());
        assertLayout(view, "10rem minmax(0, 1fr)",
                "\"header header\" \"nav main\" "
                        + "\"nav aside\" \"footer footer\"");

        ElementSizeSimulator.report(view.page(), 599, 600);
        assertEquals("Page is 599 px wide · layout: narrow", status());
        assertLayout(view, "minmax(0, 1fr)",
                "\"header\" \"main\" \"nav\" \"aside\" \"footer\"");
    }

    private static void assertLayout(PageRegionsView view, String columns,
            String areas) {
        assertEquals(columns, view.page().getTemplateColumns());
        assertEquals(areas, view.page().getTemplateAreas());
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
