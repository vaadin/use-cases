package com.example.home;

import java.util.List;

import com.example.common.BaseHomeView;
import com.example.common.UseCaseDescription;
import com.example.uc1.SortTasksView;
import com.example.uc2.InboxView;
import com.example.uc3.ProductDetailView;
import com.example.uc4.CartStepView;
import com.example.uc5.LiveScoreboardView;
import com.example.uc6.ColorSchemeSwitchView;
import com.example.uc7.SortGridView;
import com.example.views.MainLayout;

import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;

@Route(value = "", layout = MainLayout.class)
@UseCaseDescription("Animating server-driven UI changes with the browser's View Transitions API")
@Menu(order = 0, title = "Home")
public class HomeView extends BaseHomeView {

    public HomeView() {
        super("View Transitions — use cases",
                "Each card below animates a change that the server makes to "
                        + "the UI. UI.enableViewTransition() asks the browser "
                        + "to apply the changes of one response inside a "
                        + "view transition; CSS decides how they animate. "
                        + "The API is experimental and needs the "
                        + "viewTransitions feature flag. Browsers without "
                        + "the View Transitions API apply the changes "
                        + "without animation.");
        add(new H2("How it works"), new UnorderedList(new ListItem(
                "Without names, the browser cross-fades the whole page from "
                        + "the old state to the new one."),
                new ListItem("A view-transition-name is not a CSS class and "
                        + "not an animation. It tells the browser that an "
                        + "element is the same thing before and after the "
                        + "change. The browser then moves and resizes it "
                        + "to its new place on its own. No CSS rule needs "
                        + "to define the name."),
                new ListItem("A name must be unique on the page while the "
                        + "transition runs. If two elements share it, the "
                        + "browser skips the whole transition."),
                new ListItem("Any other animation, such as a slide or a "
                        + "reveal, is CSS that targets the name with the "
                        + "::view-transition-old(), ::view-transition-new() "
                        + "and ::view-transition-group() pseudo-elements. "
                        + "Vaadin has no ready-made animations yet "
                        + "(API-GAPS.md #10).")));
        addGroup("Moving items in a list", VaadinIcon.EXCHANGE, Accent.BLUE,
                List.of(SortTasksView.class, InboxView.class,
                        LiveScoreboardView.class));
        addGroup("Morphing from one state to another", VaadinIcon.EXPAND,
                Accent.PURPLE,
                List.of(ProductDetailView.class, ColorSchemeSwitchView.class));
        addGroup("Navigation and components", VaadinIcon.ROAD_SPLIT,
                Accent.GREEN, List.of(CartStepView.class, SortGridView.class));
    }
}
