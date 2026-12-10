# Keyboard shortcuts — API gaps

Where `Shortcuts`, `ShortcutRegistration`, `ClickNotifier#addClickShortcut`
and `Focusable#addFocusShortcut` made a use case in this module impossible,
awkward or surprising. Every entry was checked in Chromium against the
running app, not only read from the source.

## 1. No "Ctrl on Windows and Linux, Cmd on a Mac" modifier

**Where it bites:** UC1 / SaveDraftView.java, UC2 / SaveFormView.java, UC3 / DialogEditorView.java, UC4 / UndoView.java, UC6 / PanelShortcutsView.java, UC8 / FieldTogglesView.java
**Symptom:** the modifiers of a shortcut must match exactly, and `KeyModifier` has `CONTROL` and `META` but nothing for "the platform's command key". Every save, undo or send shortcut is registered twice, once per modifier, with the same command. A Ctrl+S registration alone does nothing on a Mac, where users press Cmd+S.
**Workaround used:** two registrations per shortcut.
**Suggested API:** a `KeyModifier.PRIMARY` (or `ShortcutRegistration#withPrimaryModifier()`) that the browser resolves to Meta on Apple platforms and to Control elsewhere.

## 2. The server gets the field's old value unless the focus is reset

**Where it bites:** UC1 / SaveDraftView.java, UC2 / SaveFormView.java, UC6 / PanelShortcutsView.java, UC8 / FieldTogglesView.java, UC9 / GridKeysView.java, UC10 / ChatComposerView.java
**Symptom:** text fields send their value on `change` (`ValueChangeMode.ON_CHANGE`, the default), which does not fire while the user keeps typing. A shortcut pressed in the field therefore runs with the value from before the last edit: Ctrl+S in UC1 saved the old draft, and Enter in UC10's search field searched for an empty string. Enter does not help either: a shortcut prevents the default of its key, so the Enter that would commit the value never reaches the field. `resetFocusOnActiveElement()` fixes it by blurring and refocusing the field, which sends the value. It is off by default, also for `addClickShortcut`, and the blur also runs the field's blur listeners and validation on every key press.
**Workaround used:** `resetFocusOnActiveElement()` on every shortcut that reads a field. UC1 has a checkbox that turns it off to show the old value being saved.
**Suggested API:** send the pending value of the focused field with the shortcut event, without moving the focus, and make that the default.
Upstream: https://github.com/vaadin/flow/issues/7046 (fix in review: https://github.com/vaadin/flow/pull/27743)

## 3. A click shortcut lets the browser's own shortcut run too

**Where it bites:** UC2 / SaveFormView.java
**Symptom:** `addClickShortcut` calls `allowBrowserDefault()`, unlike `Shortcuts.addShortcutListener`. A Ctrl+S click shortcut on a Save button saves the form and also opens the browser's "Save Page" dialog. The difference between the two methods is not visible at the call site.
**Workaround used:** `setBrowserDefaultAllowed(false)` on the registration. It returns `void`, so it can not be chained after `resetFocusOnActiveElement()` like the other options.
**Suggested API:** prevent the default for shortcuts with a modifier, where the browser's action is almost never wanted, and give `setBrowserDefaultAllowed` a chainable counterpart such as `preventBrowserDefault()`.

## 4. No way to skip key presses typed into a field

**Where it bites:** UC4 / UndoView.java, UC5 / SingleKeyView.java, UC9 / GridKeysView.java
**Symptom:** a shortcut that listens on the UI, or on a container that holds fields, also runs for key presses in those fields, and prevents their default. "N" and "/" registered as shortcuts can no longer be typed into any text field of the view (UC5). A page-wide Ctrl+Z undoes the view's last change instead of the typing in the focused field (UC4). Delete in a grid's inline editor would delete the row (UC9). `listenOn` can narrow the shortcut to a container, but key presses only reach a container that has focus, so a page-wide single-key shortcut has no working scope.
**Workaround used:** `MissingAPI#addShortcutOutsideFields`, a keydown listener with its own filter that skips `input`, `textarea` and editable elements (UC5). `listenOn(board)` with a focusable board (UC4). Removing the grid's shortcuts while the editor is open (UC9).
**Suggested API:** an option such as `ShortcutRegistration#ignoreEditableTargets()`, on by default for shortcuts without a modifier.
Upstream: https://github.com/vaadin/flow/issues/5473, https://github.com/vaadin/flow/issues/11845

## 5. Characters typed with Shift need Shift in the modifiers

**Where it bites:** UC7 / FieldHelpView.java
**Symptom:** the key is matched against `event.key` or `event.code`, and the modifiers must match exactly. "?" is typed with Shift, so `Key.of("?")` with `CONTROL` never runs: the browser reports Shift as held, and Shift is not allowed. Registered with `CONTROL` and `SHIFT` it works. Which keys need Shift depends on the keyboard layout, so a shortcut for a character can work on one layout and not on another.
**Workaround used:** `Key.of("?"), KeyModifier.CONTROL, KeyModifier.SHIFT`.
**Suggested API:** when the key is a printable character, match `event.key` and ignore Shift, as most web apps do for "?".

## 6. No key sequences

**Where it bites:** UC5 / SingleKeyView.java
**Symptom:** many apps navigate with two-key sequences, e.g. "g" then "i" for the inbox. A `ShortcutRegistration` has one primary key, so a sequence can not be expressed.
**Workaround used:** none; UC5 shows single keys only.
**Suggested API:** e.g. `Shortcuts.addShortcutListener(owner, command, KeySequence.of(Key.KEY_G, Key.KEY_I))` with a timeout between the keys.

## 7. Shortcuts run while an input method is composing text

**Where it bites:** UC10 / ChatComposerView.java
**Symptom:** the shortcut filter does not check `event.isComposing`. With an input method editor (Chinese, Japanese, Korean), Enter first confirms the composed word; that Enter also runs an Enter shortcut, so the chat sends a half-written message. Checked with a `keydown` that has `isComposing: true`.
**Workaround used:** none in UC10. `MissingAPI#addShortcutOutsideFields` skips composing key presses.
**Suggested API:** ignore key presses with `isComposing` in the shortcut filter.

## 8. A shortcut runs after the field's own key handling

**Where it bites:** UC8 / FieldTogglesView.java
**Symptom:** `IntegerField` steps its value on Arrow Up and Arrow Down, with or without Shift. A Shift+Arrow Up shortcut on the field runs after the field has already stepped by 1, so typing 7 and pressing Shift+Arrow Up gave 18, not 17. The shortcut can not stop the field's handling, because the field gets the key press first.
**Workaround used:** UC8 uses Page Up and Page Down, which the field does not handle.
**Suggested API:** a way to register a shortcut in the capture phase, or documentation of which keys each field handles itself.

## 9. A view's shortcut does not prevent the browser's action while a dialog is open

**Where it bites:** UC3 / DialogEditorView.java
**Symptom:** while a dialog is open, the filter of a shortcut owned by the view ignores key presses from the dialog completely. So Ctrl+S in the dialog's field does not save the list, as wanted, but its default is not prevented either: the browser's "Save Page" dialog opens. The dialog's default modality, `ModalityMode.VISUAL`, does not block requests, so the filter is the only thing that keeps the view's shortcuts quiet.
**Workaround used:** none; the view tells the reader.
**Suggested API:** keep preventing the default of a matching key press that the filter ignores because of the overlay, or an option for it.

## 10. Browserless tests can only fire shortcuts on the UI

**Where it bites:** the tests of UC3–UC10
**Symptom:** `fireShortcut` dispatches the key press on the UI, or on the open modal component, and evaluates the shortcut filters on the server. Several things a shortcut depends on are not simulated:
- A key press inside a component, for shortcuts with `listenOn(field)` or `listenOn(panel)`, has no public API.
- A filter declared by the application, like the one in `MissingAPI`, never matches, so UC5's default mode can not be tested.
- Where the key press came from, e.g. from inside a dialog, so UC3's "the view's shortcuts stay quiet" can not be tested.
- Focus and the value of a field that has not been sent yet, so gap 2 can not be shown in a test.
- A dialog becomes the modal component only in the round trip after `open()`, so `fireShortcut` right after opening it goes to the UI.
**Workaround used:** `ShortcutTestSupport#fireShortcutOn`, which calls the internal `com.vaadin.browserless.internal.Shortcuts._fireShortcut`. The browser-only behaviour was checked in Chromium.
**Suggested API:** a public `fireShortcut(Component target, Key key, KeyModifier... modifiers)`, and simulations for application filters and for key presses from an overlay.
