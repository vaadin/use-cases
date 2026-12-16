package com.example.uc2;

import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.vaadin.firitin.components.cssgrid.CssGrid;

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
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC2 — Cards that fill the row.
 * <p>
 * A product catalog shows as many cards per row as fit, without breakpoints:
 * the layout gets a minimum column width and picks the column count from its
 * own width. The reader changes the smallest card width and limits the number
 * of columns.
 */
@Route(value = "uc2", layout = MainLayout.class)
@PageTitle("UC2 — Cards that fill the row")
@UseCaseDescription("A product catalog that shows as many cards per row as fit, without breakpoints")
@Menu(order = 2, title = "UC2 — Cards that fill the row")
@StyleSheet("uc2.css")
public class ProductGalleryView extends VerticalLayout {

    private static final List<String> PRODUCTS = List.of("Desk lamp",
            "Office chair", "Monitor arm", "Standing desk", "Keyboard",
            "Footrest", "Cable tray", "Webcam", "Headset", "Plant pot");

    private static final String GAP = "1rem";

    private final CssGrid gallery = new CssGrid();
    private final Select<Integer> minWidth = new Select<>();
    private final Select<Integer> maxColumns = new Select<>();
    private final Span template = new Span();
    private int productCount = 3;

    public ProductGalleryView() {
        addClassName("uc2-view");
        add(new H1("UC2 — Cards that fill the row"));
        add(new Paragraph("The gallery has as many columns as fit. Make the "
                + "window wider or narrower: cards move to the next row, and "
                + "no breakpoint is involved. Change the smallest card "
                + "width, or limit the number of columns."));

        minWidth.setLabel("Smallest card width");
        minWidth.setItems(160, 240, 320);
        minWidth.setItemLabelGenerator(px -> px + " px");
        minWidth.setValue(240);
        maxColumns.setLabel("Columns at most");
        maxColumns.setItems(0, 2, 3, 4);
        maxColumns.setItemLabelGenerator(
                n -> n == 0 ? "As many as fit" : Integer.toString(n));
        maxColumns.setValue(0);
        minWidth.addValueChangeListener(e -> updateColumns());
        maxColumns.addValueChangeListener(e -> updateColumns());

        Button add = new Button("Add a product", e -> {
            productCount = Math.min(PRODUCTS.size(), productCount + 1);
            showProducts();
        });
        Button remove = new Button("Remove a product", e -> {
            productCount = Math.max(1, productCount - 1);
            showProducts();
        });
        HorizontalLayout controls = new HorizontalLayout(minWidth, maxColumns,
                add, remove);
        controls.setWrap(true);
        controls.setAlignItems(FlexComponent.Alignment.END);

        template.addClassName("grid-template");
        gallery.addClassName("uc2-gallery");
        gallery.setWidthFull();
        gallery.setGap(GAP);
        updateColumns();
        showProducts();

        add(controls, template, gallery);
        add(new BuiltWith("a minimum column width",
                "CSS grid · Viritin CssGrid")
                .point("setTemplateColumns(\"repeat(auto-fill, minmax(min(100%, 240px), 1fr))\") lets the browser pick the column count from the width of the layout itself, not the server.")
                .point("The columns share the width that is left. Empty columns stay, so a short last row keeps the card width.")
                .point("A maximum column count has no setter: the view builds a max() formula that subtracts the gaps, so it repeats the gap value.")
                .point("The line above the gallery shows the template the view passes to setTemplateColumns.")
                .java("uc2/ProductGalleryView", "columns"));
    }

    // tag::columns[]
    private void updateColumns() {
        String min = "min(100%, " + minWidth.getValue() + "px)";
        int max = maxColumns.getValue();
        if (max > 0) {
            // The column is at least 1/max of the width that the gaps leave.
            min = "max(" + min + ", (100% - " + (max - 1) + " * " + GAP + ") / "
                    + max + ")";
        }
        String columns = "repeat(auto-fill, minmax(" + min + ", 1fr))";
        gallery.setTemplateColumns(columns);
        template.setText("grid-template-columns: " + columns);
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
    CssGrid gallery() {
        return gallery;
    }
}
