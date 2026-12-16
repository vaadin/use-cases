package com.example.uc3;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.vaadin.firitin.components.cssgrid.Area;
import org.vaadin.firitin.components.cssgrid.CssGrid;
import org.vaadin.firitin.components.cssgrid.Row;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.signals.Signal;

/**
 * UC3 — Page regions by width.
 * <p>
 * A page with a header, navigation, main content, a side panel and a footer,
 * each added with {@code withArea} and a typed {@code Area}. Three area
 * templates rearrange the regions by the width of the grid itself, not of the
 * window: a single column, then navigation beside the content, then three
 * columns. {@code CssGrid} has no breakpoints, so the view switches the layouts
 * on the server from {@code Element#sizeSignal()}, and each switch takes a
 * round trip (API-GAPS.md #3).
 */
@Route(value = "uc3", layout = MainLayout.class)
@PageTitle("UC3 — Page regions by width")
@UseCaseDescription("Rearranging the header, navigation, content and side panel by the space the page has")
@Menu(order = 3, title = "UC3 — Page regions by width")
@StyleSheet("uc3.css")
public class PageRegionsView extends VerticalLayout {

    /** The width of the frame around the page. */
    enum FrameWidth {
        FULL("Full width", "100%"),
        MEDIUM("700 px", "700px"),
        NARROW("400 px", "400px");

        final String label;
        final String width;

        FrameWidth(String label, String width) {
            this.label = label;
            this.width = width;
        }
    }

    /** The layouts of the page, by the smallest width they need. */
    enum Arrangement {
        NARROW("narrow", 0), MEDIUM("medium", 600), WIDE("wide", 900);

        final String label;
        final int minWidth;

        Arrangement(String label, int minWidth) {
            this.label = label;
            this.minWidth = minWidth;
        }

        static Arrangement forWidth(int width) {
            Arrangement match = NARROW;
            for (Arrangement arrangement : values()) {
                if (width >= arrangement.minWidth) {
                    match = arrangement;
                }
            }
            return match;
        }
    }

    private static final Area HEADER = new Area("header");
    private static final Area NAV = new Area("nav");
    private static final Area MAIN = new Area("main");
    private static final Area ASIDE = new Area("aside");
    private static final Area FOOTER = new Area("footer");

    private final CssGrid page = new CssGrid();
    private final Div header = region("Header", "uc3-header");
    private final Div nav = region("Navigation", "uc3-nav");
    private final Div main = region("Main content", "uc3-main");
    private final Div aside = region("Side panel", "uc3-aside");
    private final Div footer = region("Footer", "uc3-footer");

    public PageRegionsView() {
        addClassName("uc3-view");
        add(new H1("UC3 — Page regions by width"));
        add(new Paragraph("Each region of the page below sits in its own "
                + "cell. Pick a frame width, or resize the window: below "
                + "600 px the regions stack, from 600 px the navigation "
                + "moves beside the content, and from 900 px the side panel "
                + "gets its own column. The layout follows the width of the "
                + "page itself, not of the window."));

        RadioButtonGroup<FrameWidth> frame = new RadioButtonGroup<>(
                "Frame width");
        frame.setItems(FrameWidth.values());
        frame.setItemLabelGenerator(f -> f.label);
        frame.setValue(FrameWidth.FULL);
        frame.addValueChangeListener(e -> page.setMaxWidth(e.getValue().width));

        page.addClassName("uc3-page");
        page.setWidthFull();
        page.setGap("0.5rem");
        page.add(header).withArea(HEADER);
        page.add(nav).withArea(NAV);
        page.add(main).withArea(MAIN);
        page.add(aside).withArea(ASIDE);
        page.add(footer).withArea(FOOTER);

        // tag::breakpoints[]
        Signal<Arrangement> arrangement = page.getElement().sizeSignal()
                .map(size -> Arrangement.forWidth(size.width()));
        Signal.effect(page, () -> arrange(arrangement.get()));
        // end::breakpoints[]

        Span status = new Span();
        status.addClassName("uc3-status");
        status.bindText(Signal.computed(
                () -> "Page is " + page.getElement().sizeSignal().get().width()
                        + " px wide · layout: " + arrangement.get().label));

        add(frame, status, page);
        add(new BuiltWith("layouts by width",
                "CSS grid · Viritin CssGrid · server round trip")
                .point("Element#sizeSignal() reports the width of the grid; a signal maps it to one of three layouts.")
                .point("Each region is added with withArea(area), using typed Area records. An effect switches the layout with setTemplateColumns and setTemplateAreas(Row...), which draw where each area goes.")
                .point("The browser reports every resize to the server, and the first layout is the narrow one until the first report (API-GAPS.md #3).")
                .java("uc3/PageRegionsView", "breakpoints")
                .java("uc3/PageRegionsView", "arrange"));
    }

    // tag::arrange[]
    private void arrange(Arrangement arrangement) {
        switch (arrangement) {
        case NARROW -> {
            page.setTemplateColumns("minmax(0, 1fr)");
            page.setTemplateAreas(new Row(HEADER), new Row(MAIN), new Row(NAV),
                    new Row(ASIDE), new Row(FOOTER));
        }
        case MEDIUM -> {
            page.setTemplateColumns("10rem", "minmax(0, 1fr)");
            page.setTemplateAreas(new Row(HEADER, HEADER), new Row(NAV, MAIN),
                    new Row(NAV, ASIDE), new Row(FOOTER, FOOTER));
        }
        case WIDE -> {
            page.setTemplateColumns("10rem", "minmax(0, 1fr)", "12rem");
            page.setTemplateAreas(new Row(HEADER, HEADER, HEADER),
                    new Row(NAV, MAIN, ASIDE), new Row(FOOTER, FOOTER, FOOTER));
        }
        }
    }
    // end::arrange[]

    private static Div region(String text, String className) {
        Div region = new Div(text);
        region.addClassNames("uc3-region", className);
        return region;
    }

    // Package-private test seam.
    CssGrid page() {
        return page;
    }
}
