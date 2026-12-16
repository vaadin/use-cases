package com.example.uc7;

import java.util.ArrayList;
import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.vaadin.firitin.components.cssgrid.CssGrid;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.dom.Style.AlignSelf;
import com.vaadin.flow.dom.Style.JustifyContent;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC7 — Caption over a picture.
 * <p>
 * Event banners with a caption and a badge on top of the picture. All three are
 * placed in the same single grid cell and aligned in it, so they overlap
 * without absolute positioning: the banner still gets its height from its
 * content, and a long caption can not spill out of it.
 */
@Route(value = "uc7", layout = MainLayout.class)
@PageTitle("UC7 — Caption over a picture")
@UseCaseDescription("Putting a caption and a badge on top of a picture without absolute positioning")
@Menu(order = 7, title = "UC7 — Caption over a picture")
@StyleSheet("uc7.css")
public class CaptionOverlayView extends VerticalLayout {

    /** Where the caption sits on the picture. */
    enum CaptionPosition {
        TOP("Top", AlignSelf.START), BOTTOM("Bottom", AlignSelf.END);

        final String label;
        final AlignSelf alignment;

        CaptionPosition(String label, AlignSelf alignment) {
            this.label = label;
            this.alignment = alignment;
        }
    }

    /** A banner grid and the two items that are moved inside it. */
    record Banner(CssGrid grid, Span badge, Div caption) {
    }

    private final List<Banner> banners = new ArrayList<>();

    public CaptionOverlayView() {
        addClassName("uc7-view");
        add(new H1("UC7 — Caption over a picture"));
        add(new Paragraph("The picture, the caption and the badge share one "
                + "grid cell. Each is aligned in that cell: the caption at "
                + "the top or the bottom, and the badge in the right corner "
                + "on the other side. "
                + "Nothing is positioned absolutely, so a long caption makes "
                + "the banner taller instead of overflowing it."));

        RadioButtonGroup<CaptionPosition> position = new RadioButtonGroup<>(
                "Caption position");
        position.setItems(CaptionPosition.values());
        position.setItemLabelGenerator(p -> p.label);
        position.setValue(CaptionPosition.BOTTOM);

        CssGrid row = new CssGrid();
        row.setWidthFull();
        row.setTemplateColumns(
                "repeat(auto-fill, minmax(min(100%, 14rem), 1fr))");
        row.setGap("1rem");
        row.add(banner("Design meetup", "Thursday 18:00 · Room 4", "New", 1),
                banner("Accessibility workshop",
                        "Friday 10:00 · Main hall · Bring a laptop with a "
                                + "screen reader installed",
                        "Few seats left", 2),
                banner("Release party", "Next Monday 17:00 · Rooftop", "Free",
                        3));
        position.addValueChangeListener(
                e -> banners.forEach(banner -> arrange(banner, e.getValue())));

        add(position, row);
        add(new BuiltWith("items in the same cell",
                "CSS grid · Viritin CssGrid")
                .point("The banner is a one-cell grid. The picture, the caption and the badge all get add(item).withColumns(1, 2).withRows(1, 2).")
                .point("GridCell.withAlign(Style.AlignSelf) and withJustifySelf(Style.JustifyContent) move an item inside the cell without taking it out of the layout.")
                .point("Changing the caption position later goes through the style: a GridCell is only returned by add() (API-GAPS.md #8).")
                .point("Components added later are drawn on top, so the picture is added first.")
                .java("uc7/CaptionOverlayView", "banner"));
    }

    // tag::banner[]
    private CssGrid banner(String title, String details, String badgeText,
            int picture) {
        CssGrid banner = new CssGrid();
        banner.addClassName("uc7-banner");
        banner.setTemplateRows("minmax(10rem, auto)");

        Div image = new Div();
        image.addClassNames("uc7-picture", "uc7-picture-" + picture);
        Div caption = new Div(new Span(title), new Span(details));
        caption.addClassName("uc7-caption");
        Span badge = new Span(badgeText);
        badge.addClassName("uc7-badge");
        // withColumn(int) does nothing, so the cell is given as line ranges.
        banner.add(image).withColumns(1, 2).withRows(1, 2);
        banner.add(caption).withColumns(1, 2).withRows(1, 2)
                .withAlign(CaptionPosition.BOTTOM.alignment);
        banner.add(badge).withColumns(1, 2).withRows(1, 2)
                .withAlign(AlignSelf.START).withJustifySelf(JustifyContent.END);

        Banner parts = new Banner(banner, badge, caption);
        banners.add(parts);
        return banner;
    }

    private static void arrange(Banner banner, CaptionPosition position) {
        banner.caption().getStyle().setAlignSelf(position.alignment);
        banner.badge().getStyle()
                .setAlignSelf(position == CaptionPosition.TOP ? AlignSelf.END
                        : AlignSelf.START);
    }
    // end::banner[]

    // Package-private test seam.
    List<Banner> banners() {
        return banners;
    }
}
