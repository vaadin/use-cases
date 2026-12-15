package com.example.uc3;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.cssgrid.GridLayout;
import com.example.cssgrid.GridLayout.Breakpoint;
import com.example.cssgrid.Placement;
import com.example.cssgrid.Track;
import com.example.views.MainLayout;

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
 * each placed in a named grid area. Three breakpoints rearrange the areas by
 * the width of the grid itself, not of the window: a single column, then
 * navigation beside the content, then three columns. The breakpoints run on the
 * server from {@code Element#sizeSignal()}, so each switch takes a round trip
 * (API-GAPS.md #3).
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

    private final GridLayout page = new GridLayout();

    public PageRegionsView() {
        addClassName("uc3-view");
        add(new H1("UC3 — Page regions by width"));
        add(new Paragraph("Each region of the page below sits in a named "
                + "area. Pick a frame width, or resize the window: below "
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
        page.add(region("Header", "uc3-header"), Placement.area("header"));
        page.add(region("Navigation", "uc3-nav"), Placement.area("nav"));
        page.add(region("Main content", "uc3-main"), Placement.area("main"));
        page.add(region("Side panel", "uc3-aside"), Placement.area("aside"));
        page.add(region("Footer", "uc3-footer"), Placement.area("footer"));
        // tag::breakpoints[]
        page.setBreakpoints(new Breakpoint("narrow", 0, grid -> {
            grid.setColumns(Track.fr(1));
            grid.setAreas("header", "main", "nav", "aside", "footer");
        }), new Breakpoint("medium", 600, grid -> {
            grid.setColumns(Track.rem(10), Track.fr(1));
            grid.setAreas("header header", "nav main", "nav aside",
                    "footer footer");
        }), new Breakpoint("wide", 900, grid -> {
            grid.setColumns(Track.rem(10), Track.fr(1), Track.rem(12));
            grid.setAreas("header header header", "nav main aside",
                    "footer footer footer");
        }));
        // end::breakpoints[]

        Span status = new Span();
        status.addClassName("uc3-status");
        status.bindText(Signal.computed(() -> {
            Breakpoint breakpoint = page.activeBreakpointSignal().get();
            return "Page is " + page.getElement().sizeSignal().get().width()
                    + " px wide · layout: "
                    + (breakpoint == null ? "—" : breakpoint.name());
        }));

        add(frame, status, page);
        add(new BuiltWith("named areas and breakpoints",
                "CSS grid · Java API · server round trip")
                .point("Each region gets Placement.area(\"nav\") and so on once; only the area map changes per breakpoint.")
                .point("setBreakpoints(...) reads the width of the grid from Element#sizeSignal() and runs the layout of the widest breakpoint that fits.")
                .point("The browser reports every resize to the server, and the first layout is the narrow one until the first report (API-GAPS.md #3).")
                .java("uc3/PageRegionsView", "breakpoints"));
    }

    private static Div region(String text, String className) {
        Div region = new Div(text);
        region.addClassNames("uc3-region", className);
        return region;
    }

    // Package-private test seam.
    GridLayout page() {
        return page;
    }
}
