# CSS Grid Layout — use cases

A standalone Spring Boot demo of layouts that need a CSS grid: items lined up
in rows and columns at the same time, spanning several cells, or placed in
named areas. Vaadin Flow has no general grid layout, so the module brings its
own `GridLayout` (`com.example.cssgrid`). It has a typed Java API (`Track`,
`Placement`). Every setter that takes tracks also takes the CSS value as a
string, and `getStyle()` reaches the rest. Where
the current API falls short is recorded in [API-GAPS.md](API-GAPS.md).

| # | View | What it shows |
| - | ---- | ------------- |
| UC1 | Dashboard tiles | KPI tiles, a chart that spans 2 × 2 cells and a table across all columns. The column count follows the width, and the chart size can be changed. |
| UC2 | Cards that fill the row | A product gallery with `repeat(auto-fill, minmax(240px, 1fr))`: as many cards per row as fit, without breakpoints. Compares `auto-fill` with `auto-fit`. |
| UC3 | Page regions by width | Header, navigation, content, side panel and footer in named areas, rearranged at 600 and 900 px of the page's own width. The breakpoints run on the server from `Element#sizeSignal()`. |
| UC4 | Week calendar | Days as columns and half hours as rows. A new meeting is placed by its day and spans one row per half hour. Meetings can be dragged to another day or time. |
| UC5 | Filling holes in a mosaic | Tiles of mixed sizes. Dense packing fills most of the holes that large tiles leave. |
| UC6 | Labels aligned across cards | Order cards that use `subgrid`, so the values in all cards start at the same position. |
| UC7 | Caption over a picture | A picture, a caption and a badge in one grid cell, aligned in it instead of positioned absolutely. |
| UC8 | Full-width images in an article | Named column lines keep text in a readable column while figures use the full width. The same columns are defined with the typed API and as a CSS string. |

## Run

```
./mvnw -pl common install -DskipTests
./mvnw -pl css-grid spring-boot:run
```

Open <http://localhost:8080/>.
