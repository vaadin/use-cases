package com.example.common.layout;

import com.example.common.FeatureFlag;
import com.example.common.TestMainLayout;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

@FeatureFlag("viewTransitions")
@Route(value = "feature-flag", layout = TestMainLayout.class)
public class FeatureFlagView extends Div {
}
