package com.example.home;

import java.util.List;

import com.example.common.BaseHomeView;
import com.example.common.UseCaseDescription;
import com.example.uc1.DashboardView;
import com.example.uc2.ProductGalleryView;
import com.example.uc3.PageRegionsView;
import com.example.uc4.WeekCalendarView;
import com.example.uc5.PhotoMosaicView;
import com.example.uc6.AlignedCardsView;
import com.example.uc7.CaptionOverlayView;
import com.example.uc8.ArticleBreakoutView;
import com.example.views.MainLayout;

import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;

@Route(value = "", layout = MainLayout.class)
@UseCaseDescription("Laying out components in rows and columns at the same time with CSS grid")
@Menu(order = 0, title = "Home")
public class HomeView extends BaseHomeView {

    public HomeView() {
        super("CSS Grid Layout — use cases",
                "Flex layouts line items up in one direction. A CSS grid lines "
                        + "them up in rows and columns at once and lets an item "
                        + "span several cells. Vaadin has no general grid layout "
                        + "yet, so these views use a copy of a proposed "
                        + "GridLayout component. Its Java API follows the CSS "
                        + "grid properties: column and row templates are CSS "
                        + "strings, and a GridPosition places a component.");
        addGroup("Tiles and cards", VaadinIcon.GRID_SMALL, Accent.BLUE,
                List.of(DashboardView.class, ProductGalleryView.class,
                        PhotoMosaicView.class));
        addGroup("Page structure", VaadinIcon.LAYOUT, Accent.GREEN,
                List.of(PageRegionsView.class, ArticleBreakoutView.class));
        addGroup("Exact positions", VaadinIcon.CROSSHAIRS, Accent.PURPLE,
                List.of(WeekCalendarView.class, AlignedCardsView.class,
                        CaptionOverlayView.class));
    }
}
