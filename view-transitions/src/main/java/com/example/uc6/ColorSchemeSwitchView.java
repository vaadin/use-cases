package com.example.uc6;

import com.example.common.BuiltWith;
import com.example.common.UnreleasedApi;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.page.ColorScheme;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC6 — Switch the color scheme.
 * <p>
 * Toggling between light and dark changes the color of every element on the
 * page at once, which looks like a flash. With
 * {@link UI#enableViewTransition()} the old colors cross-fade into the new
 * ones. With "Reveal from the button" ticked, the new scheme instead grows out
 * of the clicked button in a circle.
 * <p>
 * The circle needs the click position in the
 * {@code ::view-transition-new(root)} CSS rule. That pseudo-element belongs to
 * the {@code html} element, which Flow has no API for, so the view sets two
 * custom properties on it with a JavaScript call ({@code API-GAPS.md} #2). The
 * call is part of the same response, so it runs before the animation starts.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/24816")
@Route(value = "uc6", layout = MainLayout.class)
@PageTitle("UC6 — Switch the color scheme")
@UseCaseDescription("Cross-fading or revealing a new color scheme instead of flashing it")
@Menu(order = 6, title = "UC6 — Switch the color scheme")
@StyleSheet("uc6.css")
public class ColorSchemeSwitchView extends VerticalLayout {

    private final Checkbox reveal = new Checkbox("Reveal from the button",
            true);

    public ColorSchemeSwitchView() {
        addClassName("uc6-view");
        add(new H1("UC6 — Switch the color scheme"));
        add(new Paragraph("Switch between light and dark. The new scheme "
                + "grows out of the clicked button in a circle; untick \"Reveal "
                + "from the button\" for a plain cross-fade. Leaving this "
                + "page keeps the scheme you picked for the rest of the "
                + "tab."));

        Button light = new Button("Light",
                e -> switchTo(ColorScheme.Value.LIGHT, e));
        Button dark = new Button("Dark",
                e -> switchTo(ColorScheme.Value.DARK, e));
        HorizontalLayout controls = new HorizontalLayout(light, dark, reveal);
        controls.setAlignItems(Alignment.CENTER);
        controls.setWrap(true);

        add(controls, new BuiltWith(
                "enableViewTransition() + a clip-path animation on the root")
                .point("The click listener calls UI.enableViewTransition() and then Page.setColorScheme(). The color change happens inside the transition.")
                .point("The whole page is one snapshot, ::view-transition-new(root). Its clip-path grows a circle from --uc6-x / --uc6-y.")
                .point("Those properties have to be on the html element, which only a JavaScript call can reach (API-GAPS.md #2).")
                .point("The CSS only applies while .uc6-reveal is on the page, so other views keep the default cross-fade.")
                .java("uc6/ColorSchemeSwitchView", "reveal").css("uc6.css"));
    }

    // tag::reveal[]
    private void switchTo(ColorScheme.Value scheme, ClickEvent<Button> event) {
        UI ui = UI.getCurrent();
        ui.enableViewTransition();
        if (reveal.getValue()) {
            // A keyboard click reports (0, 0): grow from the centre instead
            boolean fromKeyboard = event.getClientX() == 0
                    && event.getClientY() == 0;
            ui.getPage().executeJs(RootJs.class).setRevealOrigin(
                    fromKeyboard ? "50vw" : event.getClientX() + "px",
                    fromKeyboard ? "50vh" : event.getClientY() + "px");
        }
        setClassName("uc6-reveal", reveal.getValue());
        ui.getPage().setColorScheme(scheme);
    }

    @JsDefinition
    private interface RootJs extends JsInvokers {

        @JsExpression("""
                document.documentElement.style.setProperty('--uc6-x', $0);
                document.documentElement.style.setProperty('--uc6-y', $1);
                """)
        void setRevealOrigin(String x, String y);
    }
    // end::reveal[]
}
