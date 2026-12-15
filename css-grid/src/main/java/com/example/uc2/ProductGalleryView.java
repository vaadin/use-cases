package com.example.uc2;

import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.cssgrid.GridLayout;
import com.example.cssgrid.Track;
import com.example.views.MainLayout;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC2 — Cards that fill the row.
 * <p>
 * A product catalog shows as many cards per row as fit, without breakpoints:
 * {@code repeat(auto-fill, minmax(240px, 1fr))}. The reader switches between
 * {@code auto-fill} and {@code auto-fit} to see what happens to a row that is
 * not full, and changes the smallest card width.
 */
@Route(value = "uc2", layout = MainLayout.class)
@PageTitle("UC2 — Cards that fill the row")
@UseCaseDescription("A product catalog that shows as many cards per row as fit, without breakpoints")
@Menu(order = 2, title = "UC2 — Cards that fill the row")
@StyleSheet("uc2.css")
public class ProductGalleryView extends VerticalLayout {

    /** What a row that is not full does with its empty space. */
    enum Fill {
        KEEP_WIDTH("Keep the card width (auto-fill)"),
        STRETCH("Stretch the cards (auto-fit)");

        final String label;

        Fill(String label) {
            this.label = label;
        }
    }

    private static final List<String> PRODUCTS = List.of("Desk lamp",
            "Office chair", "Monitor arm", "Standing desk", "Keyboard",
            "Footrest", "Cable tray", "Webcam", "Headset", "Plant pot");

    private final GridLayout gallery = new GridLayout();
    private final RadioButtonGroup<Fill> fill = new RadioButtonGroup<>(
            "Space left in the last row");
    private final Select<Integer> minWidth = new Select<>();
    private final Span template = new Span();
    private int productCount = 3;

    public ProductGalleryView() {
        addClassName("uc2-view");
        add(new H1("UC2 — Cards that fill the row"));
        add(new Paragraph("The gallery has as many columns as fit. Make the "
                + "window wider or narrower: cards move to the next row, and "
                + "no breakpoint is involved. With only a few products, "
                + "compare the two ways to use the space left in the row."));

        fill.setItems(Fill.values());
        fill.setItemLabelGenerator(f -> f.label);
        fill.setValue(Fill.KEEP_WIDTH);
        minWidth.setLabel("Smallest card width");
        minWidth.setItems(160, 240, 320);
        minWidth.setItemLabelGenerator(px -> px + " px");
        minWidth.setValue(240);
        fill.addValueChangeListener(e -> updateColumns());
        minWidth.addValueChangeListener(e -> updateColumns());

        Button add = new Button("Add a product", e -> {
            productCount = Math.min(PRODUCTS.size(), productCount + 1);
            showProducts();
        });
        Button remove = new Button("Remove a product", e -> {
            productCount = Math.max(1, productCount - 1);
            showProducts();
        });
        HorizontalLayout controls = new HorizontalLayout(fill, minWidth, add,
                remove);
        controls.setWrap(true);
        controls.setAlignItems(FlexComponent.Alignment.END);

        template.addClassName("grid-template");
        gallery.addClassName("uc2-gallery");
        gallery.setWidthFull();
        gallery.setGap("1rem");
        updateColumns();
        showProducts();

        add(controls, template, gallery);
        add(new BuiltWith("auto-fill and auto-fit", "CSS grid · Java API")
                .point("Track.autoFill(...) repeats a track as often as it fits; the browser picks the column count, not the server.")
                .point("auto-fill keeps empty columns, so a short row keeps the card width. auto-fit collapses them, so the cards stretch.")
                .point("minmax(240px, 1fr) keeps every card at least 240 px wide and shares the rest of the row.")
                .java("uc2/ProductGalleryView", "columns"));
    }

    // tag::columns[]
    private void updateColumns() {
        Track card = Track.minmax(Track.px(minWidth.getValue()), Track.fr(1));
        gallery.setColumns(fill.getValue() == Fill.STRETCH ? Track.autoFit(card)
                : Track.autoFill(card));
        template.setText("grid-template-columns: " + gallery.getColumns());
    }
    // end::columns[]

    private void showProducts() {
        gallery.removeAll();
        PRODUCTS.stream().limit(productCount).map(ProductGalleryView::card)
                .forEach(gallery::add);
    }

    private static Component card(String name) {
        Div picture = new Div();
        picture.addClassName("uc2-picture");
        Span title = new Span(name);
        title.addClassName("uc2-name");
        Div card = new Div(picture, title);
        card.addClassName("uc2-card");
        return card;
    }

    // Package-private test seam.
    GridLayout gallery() {
        return gallery;
    }
}
