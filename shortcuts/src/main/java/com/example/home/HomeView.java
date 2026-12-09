package com.example.home;

import java.util.List;

import com.example.common.BaseHomeView;
import com.example.common.UseCaseDescription;
import com.example.uc1.SaveDraftView;
import com.example.uc10.ChatComposerView;
import com.example.uc2.SaveFormView;
import com.example.uc3.DialogEditorView;
import com.example.uc4.UndoView;
import com.example.uc5.SingleKeyView;
import com.example.uc6.PanelShortcutsView;
import com.example.uc7.FieldHelpView;
import com.example.uc8.FieldTogglesView;
import com.example.uc9.GridKeysView;
import com.example.views.MainLayout;

import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Keyboard Shortcuts Use Cases")
@UseCaseDescription("Handling keyboard shortcuts on the server, for the whole view or for one field")
@Menu(order = 0, title = "Home")
public class HomeView extends BaseHomeView {

    public HomeView() {
        super("Keyboard shortcuts — use cases",
                "Shortcuts.addShortcutListener, addClickShortcut and "
                        + "addFocusShortcut run server code when the user "
                        + "presses a key combination. The cards below show "
                        + "shortcuts that act on the whole view, such as "
                        + "saving with Ctrl+S, and shortcuts that belong to "
                        + "one field and must not get in the way of typing. "
                        + "Each view also shows where the API falls short.");
        addGroup("Acting on the whole view", VaadinIcon.GLOBE, Accent.BLUE,
                List.of(SaveDraftView.class, SaveFormView.class,
                        DialogEditorView.class, UndoView.class,
                        SingleKeyView.class, PanelShortcutsView.class));
        addGroup("Acting on one field", VaadinIcon.INPUT, Accent.PURPLE,
                List.of(FieldHelpView.class, FieldTogglesView.class,
                        GridKeysView.class, ChatComposerView.class));
    }
}
