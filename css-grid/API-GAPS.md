# CSS Grid Layout — API gaps

Where Vaadin's API made a use case in this module impossible, awkward or
surprising. Viritin's `CssGrid` works around the first gap. Gaps 8 to 11 are in
`CssGrid` itself; the others would affect any grid layout in Flow.

## 1. No grid layout component

**Where it bites:** every use case
**Symptom:** Flow has `HorizontalLayout`, `VerticalLayout` and `FlexLayout`
for flex box, and `FormLayout`, `Dashboard` and `Board` for one kind of grid
each. There is no general layout to set columns and rows, or to place a
component in a given cell or span. An application has to style a `Div` with
`display: grid` and write every grid property by its CSS name.
**Workaround used:** `CssGrid` from the Viritin add-on
(`in.virit:viritin` 3.10.0). It is marked `@Deprecated(forRemoval = false)`
as an early version. Its API follows the CSS grid properties:
- `setTemplateColumns(String...)`, `setTemplateRows(String...)` and
  `setAutoRows(String)` take CSS strings; `new CssGrid(n)` writes
  `repeat(n, 1fr)`;
- `setTemplateAreas(Row...)` with typed `Area` records, or raw strings;
- `setGap`, `setColumnGap` and `setRowGap`;
- `add(component)` returns a `GridCell` with `withColumns(start, end)`,
  `withRows(start, end)`, `withColumnSpan`, `withRowSpan`, `withArea`,
  `withAlign` and `withJustifySelf`. Lines count from 1, and negative lines
  such as `-1` work.

**Suggested API:** a grid layout in `vaadin-ordered-layout-flow`, with
the gaps below covered.
Upstream: https://github.com/vaadin/flow-components/issues/1535

## 2. `Style` has no setters for grid properties

**Where it bites:** `CssGrid` and the views that set styles directly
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
columns in the browser. Moving components to other cells at a given width has no API: in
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
`setTemplateColumns` and `setTemplateAreas`. Writing the queries in a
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
they can not check which area template UC3 shows, or how far a dragged meeting moves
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
**Suggested API:** the grid cell of a drop on a grid layout, e.g.
`GridLayout#addDropListener` with an event that has `getColumnLine()` and
`getRowLine()`, computed in the browser from the rendered grid.

## 8. A `GridCell` is only returned by `add()`

**Where it bites:** UC1, UC4, UC7 and UC8
**Symptom:** the only way to get a `GridCell` for a component is to add it.
`GridCell`'s constructor is private, and there is no `getCell(component)`.
Changing the chart size (UC1), moving a meeting (UC4), moving a caption
(UC7) or toggling a figure (UC8) after the component is added has no API.
Adding the component again would move it to the end of the layout, which
changes the drawing order.
**Workaround used:** the views set `grid-column`, `grid-row`,
`grid-column-start` or `align-self` through `getStyle()`, the same styles
that `GridCell` writes.
**Suggested API:** `CssGrid#getCell(Component)`, or setters on `CssGrid`
that take the component, like `setColumns(component, start, end)`.

## 9. Missing container setters and all getters

**Where it bites:** UC5 / `PhotoMosaicView.java`, and every test
**Symptom:** there is no setter for `grid-auto-flow` (dense packing),
`grid-auto-columns`, `justify-items` or `align-items`, so UC5 sets
`grid-auto-flow` through `getStyle()`. No setter has a getter, so views and
tests read the values back from `getStyle()`.
**Workaround used:** `getStyle().set(…)` and `getStyle().get(…)`.
**Suggested API:** setters for the remaining grid properties, and a getter
for each setter.

## 10. Some `GridCell` methods do not write what they say

**Where it bites:** UC4 / `WeekCalendarView.java`, UC7 /
`CaptionOverlayView.java`
**Symptom:**
- `withColumn(int)` writes nothing, so a component can not be put in one
  column without giving its end line too. UC4 and UC7 use
  `withColumns(column, column + 1)`.
- `withJustifySelf` takes `Style.JustifyContent` and writes the enum name,
  e.g. `END`. That works because CSS keywords ignore case, but `FLEX_END` or
  `SPACE_BETWEEN` write invalid values, and `justify-self` values such as
  `self-start` are missing from the enum.
- `withColumnSpan` writes `grid-column-start`, while `withColumns` writes the
  `grid-column` shorthand. Using both on one component depends on the order
  in which the browser gets them.
**Workaround used:** `withColumns` with an explicit end, and only `END` for
`withJustifySelf`.
**Suggested API:** a working `withColumn`, a `JustifySelf` enum written in
lower case, and longhand properties only.

## 11. No maximum column count for responsive columns

**Where it bites:** UC2 / `ProductGalleryView.java`
**Symptom:** "as many columns of at least 240px as fit, but at most 3" has
no setter. The view builds
`repeat(auto-fill, minmax(max(min(100%, 240px), (100% - 2 * 1rem) / 3), 1fr))`
itself. The formula repeats the gap, so changing `setGap` alone breaks the
maximum.
**Workaround used:** the view keeps the gap in a constant and passes it to
both `setGap` and the formula.
**Suggested API:** helpers for the common column templates, e.g.
`setColumns(int maxColumns, String minimumColumnWidth)`, that read the gap
themselves.
