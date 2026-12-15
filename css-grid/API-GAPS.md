# CSS Grid Layout — API gaps

Where Vaadin's API made a use case in this module impossible, awkward or
surprising. The module's own `GridLayout` (`com.example.cssgrid`) works around
the first gap. The other gaps would affect a `GridLayout` in Flow too.

## 1. No grid layout component

**Where it bites:** every use case / `cssgrid/GridLayout.java`
**Symptom:** Flow has `HorizontalLayout`, `VerticalLayout` and `FlexLayout`
for flex box, and `FormLayout`, `Dashboard` and `Board` for one kind of grid
each. There is no general layout to set columns, rows and named areas, or to
place a child in a given cell, area or span. An application has to style a
`Div` with `display: grid` and write every grid property by its CSS name.
**Workaround used:** the module's `GridLayout`, with `Track` for track lists
and `Placement` for where a child sits. Every setter that takes tracks also
takes a CSS string (UC8 uses the typed and the `String` form of
`setColumns`), and `getStyle()` reaches every property the class does not
model.
**Suggested API:** a `GridLayout` in Flow components with the same shape:
`setColumns(Track...)` / `setColumns(String)`, `setRows`, `setAutoRows`,
`setAreas(String...)`, `setAutoFlow(AutoFlow)` and
`add(Component, Placement)` / `setPlacement(Component, Placement)`.
Upstream: https://github.com/vaadin/flow-components/issues/1535

## 2. `Style` has no setters for grid properties

**Where it bites:** `cssgrid/GridLayout.java`
**Symptom:** `Style` has `setDisplay(Display.GRID)` and `setGap(String)`, but
nothing for `grid-template-columns`, `grid-template-rows`,
`grid-template-areas`, `grid-auto-rows`, `grid-auto-flow`, `grid-column`,
`grid-row` or `place-self`. It does have setters for the flex
properties (`setFlexGrow`, `setFlexBasis`, `setAlignSelf`, …).
**Workaround used:** `Style#set(String, String)` with the property name.
**Suggested API:** `Style` setters for the grid properties, matching the flex
ones, such as `setGridTemplateColumns(String)` and `setGridColumn(String)`.

## 3. Breakpoints need a server round trip

**Where it bites:** UC3 / `PageRegionsView.java`, `GridLayout#setBreakpoints`
**Symptom:** a layout that changes with the space it has is a CSS container
query (`@container (min-width: 600px) { … }`). Flow writes styles inline, and
an inline style can not hold a query. So `GridLayout` reads
`Element#sizeSignal()` and switches the areas on the server. As a result:
- the browser reports every resize of the grid to the server, not only when
  the width crosses a breakpoint;
- each switch waits for a round trip;
- the width is 0 until the first report, so a wide page first renders with
  the narrow layout and then changes.
**Workaround used:** `GridLayout#setBreakpoints(Breakpoint...)` on top of
`Element#sizeSignal()`. Writing the queries in a stylesheet would avoid the
round trip, but then the layout is no longer defined in Java.
**Suggested API:** a way to give a component styles that apply from a
container width on, applied in the browser, e.g.
`getStyle().whenContainerWidthAtLeast("600px").set(...)`. Or a size signal
that reports only when the width crosses given thresholds.

## 4. No browserless simulator for `Element#sizeSignal()`

**Where it bites:** UC3 / `PageRegionsViewTest.java`
**Symptom:** browserless tests can not set the size the browser reports, so
they can not check which breakpoint is active. They also can not check the
layout itself: where the browser puts an item depends on CSS that only a
browser evaluates.
**Workaround used:** the tests' `com.example.ElementSizeSimulator` invokes the
return channel that the size trigger registers on the element, as the browser
would. It relies on Flow internals (`ReturnChannelMap`). The tests check the
grid styles the server writes. The layout itself was checked in a browser.
**Suggested API:** a browserless helper such as
`setSize(Component, int width, int height)` that updates
`Element#sizeSignal()`.

## 5. Shadow-DOM components can not join a subgrid

**Where it bites:** UC6 / `AlignedCardsView.java`
**Symptom:** with `subgrid`, a nested grid's items line up with the outer
grid's columns. Only light-DOM children take part. `Card` puts its content in
slots of its shadow DOM, so the fields in a `Card` can not use the columns of
the grid around it.
**Workaround used:** the cards are nested `GridLayout`s styled to look like
cards.
**Suggested API:** a way to make a `Card` (and similar containers) lay out
its content on the outer grid, e.g. a theme variant that lays out the
content slot with `display: grid; grid-template-columns: subgrid`.

## 6. A nested `Alignment` type is hidden in views

**Where it bites:** UC7 / `CaptionOverlayView.java`, `cssgrid/Placement.java`
**Symptom:** the first version of `Placement` had a nested `Alignment` enum.
Views extend `VerticalLayout`, which inherits `FlexComponent.Alignment`. In a
view, the simple name `Alignment` means the inherited type, even with an
explicit import, so the code did not compile.
**Workaround used:** the enum is called `Placement.Align`.
**Suggested API:** a Flow grid layout should not add a nested type named
`Alignment`. It should reuse the existing enum where the values match, or
pick another name.

## 7. A drop does not say which grid cell it hit

**Where it bites:** UC4 / `WeekCalendarView.java`
**Symptom:** `DropEvent` gives the drop position in pixels relative to the
drop target. To turn that into a day and a time, the server would have to
repeat the browser's grid layout: the column widths, the row heights and the
gaps. The grab offset has the same problem: to keep the point where a
meeting was grabbed, the server needs the height of a row in pixels.
**Workaround used:** every half-hour slot is its own empty `DropTarget`,
placed in its cell behind the meetings, so a drop knows its day and time.
While a meeting is dragged, the meetings get `pointer-events: none` so the
pointer reaches the slots under them. The height of one slot comes from
`Element#sizeSignal()`.
**Suggested API:** the grid cell of a drop on a grid layout, e.g.
`GridLayout#addDropListener` with an event that has `getColumnLine()` and
`getRowLine()`, computed in the browser from the rendered grid.
