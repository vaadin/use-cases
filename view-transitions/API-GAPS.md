# API gaps — View Transitions

Where `UI#enableViewTransition()` (vaadin/flow#24816) made a use case
impossible, awkward or surprising. Feedback on the experimental feature is
collected in https://github.com/vaadin/flow/issues/27688.

## 1. No transition types, so no direction

**Where it bites:** UC4 / CheckoutLayout.java
**Symptom:** A step-by-step flow should slide left when going forward and right
when going back. The browser supports this with transition types
(`document.startViewTransition({ update, types: ["forward"] })`, matched in CSS
with `:active-view-transition-type(forward)`). `enableViewTransition()` takes
no arguments, and the client always calls `startViewTransition(callback)`.
**Workaround used:** The layout sets a `data-direction` attribute on itself in
the same response, and the CSS selects the animation with
`:root:has(.uc4-layout[data-direction="forward"])::view-transition-old(...)`.
The attribute stays in the DOM after the transition and has to be named per
layout.
**Suggested API:** `UI#enableViewTransition(String... types)`, passed to
`startViewTransition({ update, types })`.

## 2. Transition CSS can not get values from the server

**Where it bites:** UC6 / ColorSchemeSwitchView.java
**Symptom:** A reveal that grows from the clicked button needs the click
position in the `::view-transition-new(root)` rule. Custom properties reach that
pseudo-element only from the `html` element. Flow has no API for the `html`
element: `UI#getElement()` is `body`.
**Workaround used:** A typed `executeJs` call sets `--uc6-x` and `--uc6-y` on
`document.documentElement`. It runs in the same response, so it runs before the
animation starts.
**Suggested API:** Either a way to set style properties on the document element,
or let `enableViewTransition` carry custom properties that the client sets on
the document element for the duration of the transition.

## 3. A name only counts if it was in the DOM before the request

**Where it bites:** UC3 / ProductDetailView.java
**Symptom:** The browser reads the old state's names before the response is
applied. The clicked card therefore has to carry its `view-transition-name`
already: naming it in the click listener is too late. The natural code, "give
the clicked card and the panel the name `hero`", does nothing.
**Workaround used:** Every card gets a unique name up front
(`uc3-picture-<id>`), and the panel takes the name of the card it shows. For
long lists this means naming every item, which also makes each of them its own
group in every later transition on the page.
**Suggested API:** A way to name elements for the old snapshot only, for
example `enableViewTransition(Map<Component, String> oldNames)` that the client
applies before calling `startViewTransition`, and removes afterwards.

## 4. No way to animate a signal binding

**Where it bites:** UC5 / LiveScoreboardView.java
**Symptom:** Updates driven by signals have to call `enableViewTransition()`
from an effect, and the effect has to skip its first run (`isInitialRun()`) so
the first render is not animated. Bindings such as `bindText` or
`bindChildren` have no place to ask for a transition at all.
**Workaround used:** A `Signal.effect` that redraws the table by hand and calls
`getUI().ifPresent(UI::enableViewTransition)` when it is not the initial run.
**Suggested API:** An option on the binding, or a signal wrapper, that asks for
a transition when the bound value changes after the first render.

## 5. No typed setter for `view-transition-name` and `view-transition-class`

**Where it bites:** UC1, UC2, UC3, UC5, UC7
**Symptom:** Every view names elements with
`getStyle().set("view-transition-name", ...)`. The names must be unique in the
page while a transition captures them; a duplicate makes the browser skip the
whole transition, and nothing tells the server.
**Workaround used:** `MissingAPI.setViewTransitionName(Component, String)` and
`MissingAPI.setViewTransitionClass(Component, String)`.
**Suggested API:** `Style#setViewTransitionName(String)` and
`Style#setViewTransitionClass(String)`, like the other typed setters on
`Style`.

## 6. No way to check the request in a browserless test

**Where it bites:** every test, through `ViewTransitionTestSupport`
**Symptom:** The request is a flag in `UIInternals`, cleared when `UidlWriter`
writes the response. Browserless tests write no response, so the flag stays set
across interactions, and a test can not tell which action asked for a
transition.
**Workaround used:** `ViewTransitionTestSupport.takeTransitionRequest()` reads
`UIInternals#isViewTransitionRequested()` and clears it with
`setViewTransitionRequested(false)`, as writing the response would.
**Suggested API:** A browserless helper, for example
`BrowserlessTest#isViewTransitionRequested()` that reflects the last
round trip.

## 7. Grid rows can not take part

**Where it bites:** UC7 / SortGridView.java
**Symptom:** Sorting a `Grid` can not slide its rows to their new places.
`vaadin-grid` renders rows in the browser and reuses row elements for other
items while scrolling, so there is no component per row to name, and a name on
a row element would follow the element rather than the item.
**Workaround used:** The whole Grid gets one name and cross-fades.
**Suggested API:** A Grid option that gives each rendered row a name derived
from its item key, such as
`Grid#setRowViewTransitionNameGenerator(ValueProvider<T, String>)`.

## 8. The server never learns how the transition went

**Where it bites:** UC1, UC6
**Symptom:** The server can not tell whether the browser supports view
transitions, whether a transition was skipped (hidden tab, duplicate names) or
when it finished. A view can not, for example, hide an "Animate" option in a
browser that would never animate, or start the next step after the animation.
**Workaround used:** None; UC1 tells the reader which browsers show the jump.
**Suggested API:** Support detection in `ExtendedClientDetails`, and a
`PendingJavaScriptResult`-like handle or a `finished` listener returned by
`enableViewTransition()`.

## 9. Every transition captures the whole page

**Where it bites:** UC5 / LiveScoreboardView.java
**Symptom:** The transition wraps every change in the response, not only the
ones the caller meant. A pushed scoreboard update also animates any other
change that is in the same response, and every named element on the page,
anywhere, joins the transition. While it runs, the transition overlay covers the
page.
**Workaround used:** None; the views keep one animated area each.
**Suggested API:** A transition scoped to a component, for example
`Component#runInViewTransition(Command)` mapped to an element-scoped view
transition where the browser supports one.

## 10. `setVisible()` changes escape the transition

**Where it bites:** UC2 / InboxView.java, UC3 / ProductDetailView.java
**Symptom:** The client applies the tree changes of a response before it calls
`document.startViewTransition()`, and only the reactive flush runs inside the
update callback. Most DOM updates wait for that flush, but the `VISIBLE`
property's change listener in `SimpleElementBindingStrategy` updates the element
right away. A component hidden or shown with `setVisible()` in the same response
has therefore already changed when the browser takes the "before" snapshot.
Hiding the catalogue in UC3 made the clicked card disappear before the
snapshot, so its picture and name faded in instead of morphing.
**Workaround used:** UC3 swaps the catalogue and the panel with `replace(...)`,
and UC2 shows "Inbox zero." with an `:empty` CSS rule instead of a hidden
paragraph.
**Suggested API:** No new API: apply the tree changes inside the update
callback as well, or defer the visibility update to the flush, so every change
of the response is inside the transition.
Upstream: https://github.com/vaadin/flow/pull/24816
