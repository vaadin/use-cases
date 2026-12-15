package com.example.uc3;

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
    void regionsSitInNamedAreas() {
        navigate(PageRegionsView.class);
        assertEquals("UC3 — Page regions by width",
                findInView(H1.class).single().getText());
        assertEquals("nav", findInView(Div.class).withClassName("uc3-nav")
                .single().getStyle().get("grid-column"));
    }

    @Test
    void layoutFollowsTheReportedWidthOfThePage() {
        PageRegionsView view = navigate(PageRegionsView.class);

        // Until the browser reports a size, the width counts as 0.
        assertEquals("\"header\" \"main\" \"nav\" \"aside\" \"footer\"",
                view.page().getAreas());
        assertEquals("Page is 0 px wide · layout: narrow", status());

        ElementSizeSimulator.report(view.page(), 1000, 600);
        assertEquals("Page is 1000 px wide · layout: wide", status());
        assertEquals("10rem 1fr 12rem", view.page().getColumns());
        assertEquals("\"header header header\" \"nav main aside\" "
                + "\"footer footer footer\"", view.page().getAreas());

        ElementSizeSimulator.report(view.page(), 700, 600);
        assertEquals("Page is 700 px wide · layout: medium", status());
        assertEquals("10rem 1fr", view.page().getColumns());
        assertEquals("\"header header\" \"nav main\" \"nav aside\" "
                + "\"footer footer\"", view.page().getAreas());

        ElementSizeSimulator.report(view.page(), 599, 600);
        assertEquals("Page is 599 px wide · layout: narrow", status());
        assertEquals("1fr", view.page().getColumns());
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
