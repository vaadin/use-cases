# CSS Grid Layout — API gaps

Where Vaadin's API made a use case in this module impossible, awkward or
surprising. Viritin's `CssGrid` works around the first gap. Gap 12 is in
`CssGrid` itself; the others would affect any grid layout in Flow.

## 1. No grid layout component

**Where it bites:** every use case
**Symptom:** Flow has `HorizontalLayout`, `VerticalLayout` and `FlexLayout`
for flex box, and `FormLayout`, `Dashboard` and `Board` for one kind of grid
each. There is no general layout to set columns and rows, or to place a
component in a given cell or span. An application has to style a `Div` with
`display: grid` and write every grid property by its CSS name.
**Workaround used:** `CssGrid` from the Viritin add-on
(`in.virit:viritin` 3.10.1). It is marked `@Deprecated(forRemoval = false)`
as an early version. Its API follows the CSS grid properties, with typed
helpers for the common layouts:
- `setResponsiveColumns(minimumWidth)` and
  `setResponsiveColumns(minimumWidth, maxColumns)`, `setColumnCount(n)`,
  `setBreakoutColumns(contentMaxWidth, minimumMargin)` and
  `setSubgridColumns()`;
- `setTemplateColumns(String...)`, `setTemplateRows(String...)`,
  `setAutoRows` and `setAutoColumns` for any other CSS template;
- `setTemplateAreas(Row...)` with typed `Area` records;
- `setGap`, `setColumnGap`, `setRowGap` and `setAutoFlow(AutoFlow)`;
- `add(component)` and `getCell(component)` return a `GridCell` with
  `withColumn`, `withRow`, `withColumns`, `withRows`, spans,
  `withFullWidth`, `withFullBleed`, `withArea`, `withAlignSelf` and
  `withJustifySelf(Justify)`. Lines count from 1, and negative lines such
  as `-1` work;
- a getter for every setter.

**Suggested API:** a grid layout in `vaadin-ordered-layout-flow`, with
the gaps below covered.
Upstream: https://github.com/vaadin/flow-components/issues/1535

## 2. `Style` has no setters for grid properties

**Where it bites:** any code that styles a grid without `CssGrid`;
`CssGrid` hides it behind Viritin's own typed style wrapper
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
**Symptom:** a `repeat(auto-fill, …)` column template changes the number of
columns in the browser. Moving components to other cells at a given width
has no API: in CSS that is a container query
(`@container (min-width: 600px) { … }`). Flow writes styles inline, and an
inline style can not hold a query. So the view
reads `Element#sizeSignal()` and moves the regions on the server. As a
result:
- the browser reports every resize of the grid to the server, not only when
  the width crosses a breakpoint;
- each switch waits for a round trip;
- the width is 0 until the first report, so a wide page first renders with
  the narrow layout and then changes.
**Workaround used:** a `Signal.effect` on `Element#sizeSignal()` that calls
`setTemplateColumns` and `setTemplateAreas`. Writing the queries in a
stylesheet would avoid the round trip, but then the layout is no longer
defined in Java.
**Suggested API:** layouts by width that the browser applies, e.g.
`CssGrid#addBreakpoint(String minWidth, Consumer<CssGrid> layout)`,
written as container queries. Or a size signal that reports only when the
width crosses given thresholds.

## 4. No browserless simulator for `Element#sizeSignal()`

**Where it bites:** UC3 / `PageRegionsViewTest.java`, UC4 /
`WeekCalendarViewTest.java`
**Symptom:** browserless tests can not set the size the browser reports, so
they can not check which area template UC3 shows, or how far a dragged
meeting moves in UC4. They also can not check the layout itself: where the
browser puts a component depends on CSS that only a browser evaluates.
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
**Workaround used:** the cards are nested `CssGrid`s styled to look like
cards.
**Suggested API:** a way to make a `Card` (and similar containers) lay out
its content on the outer grid, e.g. a theme variant that lays out the
content slot with `display: grid; grid-template-columns: subgrid`.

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
**Suggested API:** the grid cell of a drop on a grid layout, computed in
the browser from the rendered grid. `CssGrid#addCellDropListener` does
this, but can not be used under a strict Content Security Policy (#12).

## 12. Cell click and drop events need `unsafe-eval`

**Where it bites:** UC4 / `WeekCalendarView.java`
**Symptom:** `CssGrid#addCellDropListener` would replace UC4's 100 slot
drop targets: its event gives the column under the pointer and the row
where the top of the dragged meeting lands. But it, like
`addCellClickListener`, sends its event data to the browser as a
JavaScript string. This app runs under a strict Content Security Policy
without `unsafe-eval`, so Flow throws a
`ContentSecurityPolicyViolationException` when the listener is added.
**Workaround used:** UC4 keeps one `DropTarget` per half-hour slot (#7).
**Suggested API:** event data declared with a `@JsDefinition` interface and
`JsSnippets`, as Flow suggests, so the events also work under a strict
policy.
