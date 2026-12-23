# CSS Grid Layout — API gaps

Where Vaadin's API made a use case in this module impossible, awkward or
surprising. The module's own `GridLayout` (`com.example.cssgrid`) works around
the first gap. The other gaps would affect a `GridLayout` in Flow too.

## 1. No grid layout component

**Where it bites:** every use case / `cssgrid/GridLayout.java`
**Symptom:** Flow has `HorizontalLayout`, `VerticalLayout` and `FlexLayout`
for flex box, and `FormLayout`, `Dashboard` and `Board` for one kind of grid
each. There is no general layout to set columns and rows, or to place a
component in a given cell or span. An application has to style a `Div` with
`display: grid` and write every grid property by its CSS name.
**Workaround used:** the module's `GridLayout`. Its API follows
`HorizontalLayout` and `VerticalLayout` and needs no CSS grid syntax:
- `setColumns(Integer)`, `setMinimumColumnWidth(String)`,
  `setColumnWidth(int, String)` and `setColumnFlexGrow(int, double)`;
- `setRowHeight`, `setRowFlexGrow` and `setMinimumRowHeight`;
- `setDenseLayout(boolean)`;
- `setSpacing`, `setColumnSpacing` and `setRowSpacing`;
- `setColspan`, `setColspanFull`, `setRowspan`, `setColumn` and `setRow`;
- horizontal and vertical component alignment with `FlexComponent.Alignment`.

Every setter has a getter, and every CSS length also takes `(float, Unit)`.
**Suggested API:** a `GridLayout` in `vaadin-ordered-layout-flow` with this
shape.
Upstream: https://github.com/vaadin/flow-components/issues/1535

## 2. `Style` has no setters for grid properties

**Where it bites:** `cssgrid/GridLayout.java`
**Symptom:** `Style` has `setDisplay(Display.GRID)`, `setGap(String)`,
`setAlignItems` and `setAlignSelf`. It has nothing for
`grid-template-columns`, `grid-template-rows`, `grid-auto-rows`,
`grid-auto-flow`, `grid-column-start` / `-end`, `grid-row-start` / `-end`,
`justify-items` or `justify-self`. It does have setters for the flex
properties (`setFlexGrow`, `setFlexBasis`, …).
**Workaround used:** `Style#set(String, String)` with the property name.
**Suggested API:** `Style` setters for the grid properties, matching the flex
ones, such as `setGridTemplateColumns(String)` and
`setGridColumnStart(String)`.

## 3. Rearranging by width needs a server round trip

**Where it bites:** UC3 / `PageRegionsView.java`
**Symptom:** `setMinimumColumnWidth` changes the number of columns in the
browser. Moving components to other cells at a given width has no API: in
CSS that is a container query (`@container (min-width: 600px) { … }`). Flow
writes styles inline, and an inline style can not hold a query. So the view
reads `Element#sizeSignal()` and moves the regions on the server. As a
result:
- the browser reports every resize of the grid to the server, not only when
  the width crosses a breakpoint;
- each switch waits for a round trip;
- the width is 0 until the first report, so a wide page first renders with
  the narrow layout and then changes.
**Workaround used:** a `Signal.effect` on `Element#sizeSignal()` that calls
`setColumns`, `setColumn`, `setRow` and so on. Writing the queries in a
stylesheet would avoid the round trip, but then the layout is no longer
defined in Java.
**Suggested API:** layouts by width that the browser applies, e.g.
`GridLayout#addBreakpoint(String minWidth, Consumer<GridLayout> layout)`,
written as container queries. Or a size signal that reports only when the
width crosses given thresholds.

## 4. No browserless simulator for `Element#sizeSignal()`

**Where it bites:** UC3 / `PageRegionsViewTest.java`, UC4 /
`WeekCalendarViewTest.java`
**Symptom:** browserless tests can not set the size the browser reports, so
they can not check which layout UC3 shows, or how far a dragged meeting moves
in UC4. They also can not check the layout itself: where the browser puts a
component depends on CSS that only a browser evaluates.
**Workaround used:** the tests' `com.example.ElementSizeSimulator` invokes the
return channel that the size trigger registers on the element, as the browser
would. It relies on Flow internals (`ReturnChannelMap`). The tests check the
settings and the styles the server writes. The layout itself was checked in a
browser.
**Suggested API:** a browserless helper such as
`setSize(Component, int width, int height)` that updates
`Element#sizeSignal()`.

## 5. Shadow-DOM components can not join a subgrid

**Where it bites:** UC6 / `AlignedCardsView.java`
**Symptom:** with `subgrid`, a nested grid's items line up with the outer
grid's columns. Only light-DOM children take part. `Card` puts its content in
slots of its shadow DOM, so the fields in a `Card` can not use the columns of
the grid around it.
**Workaround used:** the cards are plain `div`s styled to look like cards.
**Suggested API:** a way to make a `Card` (and similar containers) lay out
its content on the outer grid, e.g. a theme variant that lays out the
content slot with `display: grid; grid-template-columns: subgrid`.

## 6. No subgrid in `GridLayout`

**Where it bites:** UC6 / `AlignedCardsView.java`
**Symptom:** a card inside a `GridLayout` can not take its columns from the
layout around it. A nested `GridLayout` writes its own
`grid-template-columns`, so setting `subgrid` through `getStyle()` is
overwritten by the next column setting.
**Workaround used:** the cards are plain `div`s, and `uc6.css` gives them
`display: grid; grid-template-columns: subgrid`.
**Suggested API:** `GridLayout#setSubgrid(boolean)` (or separate column and
row variants) for a `GridLayout` that is a component of another one.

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
