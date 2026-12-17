package com.example.home;

import java.util.List;

import com.example.common.BaseHomeView;
import com.example.common.UseCaseDescription;
import com.example.uc1.NoConfigurationView;
import com.example.views.MainLayout;

import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;

@Route(value = "", layout = MainLayout.class)
@UseCaseDescription("Updating an application while people use it, without losing their work")
@Menu(order = 0, title = "Home")
public class HomeView extends BaseHomeView {

    public HomeView() {
        super("Deployment without downtime — use cases",
                "A new version is deployed during working hours: users are "
                        + "told that an update is ready, and each one is moved "
                        + "with a page reload at a moment when they lose "
                        + "nothing. Vaadin has no API for this yet. These views "
                        + "run on a prototype of it that lives in this app, and "
                        + "each view simulates the update for your own browser "
                        + "session.");
        addMenuCards(List.of(NoConfigurationView.class));
    }
}
