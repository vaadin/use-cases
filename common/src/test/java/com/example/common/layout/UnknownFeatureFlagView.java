package com.example.common.layout;

import com.example.common.FeatureFlag;
import com.example.common.TestMainLayout;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

@FeatureFlag("noSuchFeature")
@Route(value = "unknown-feature-flag", layout = TestMainLayout.class)
public class UnknownFeatureFlagView extends Div {
}
