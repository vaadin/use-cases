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
