# CSS Grid Layout — use cases

A standalone Spring Boot demo of layouts that need a CSS grid: items lined up
in rows and columns at the same time, or spanning several cells. Vaadin Flow
has no general grid layout, so the module uses a copy of the `GridLayout`
proposed on the `gridlayout` branch of
[emarc/flow-components](https://github.com/emarc/flow-components/tree/gridlayout)
(`com.example.cssgrid`, unchanged apart from the package and the import
that the move needs). Its Java API
follows the CSS grid properties: `setColumns`, `setRows`, `setTemplateAreas`
and `setAutoRows` take CSS strings, `setGap` sets the spacing, a
`GridPosition` (counted from 1, as in CSS) or `setArea` places a component,
and `setJustifySelf` / `setAlignSelf` align it in its cell. Where the API
falls short is recorded in [API-GAPS.md](API-GAPS.md).

| # | View | What it shows |
| - | ---- | ------------- |
| UC1 | Dashboard tiles | KPI tiles, a chart that spans 2 × 2 cells and a table across all columns. The column count follows the width, and the chart size can be changed. |
| UC2 | Cards that fill the row | A product gallery with a minimum column width: as many cards per row as fit, without breakpoints. The number of columns can be limited. |
| UC3 | Page regions by width | Header, navigation, content, side panel and footer in named areas, rearranged at 600 and 900 px of the page's own width. The view switches the area templates on the server from `Element#sizeSignal()`. |
| UC4 | Week calendar | Days as columns and half hours as rows. A new meeting is placed by its day and spans one row per half hour. Meetings can be dragged to another day or time. |
| UC5 | Filling holes in a mosaic | Tiles of mixed sizes. Dense packing fills most of the holes that large tiles leave. |
| UC6 | Labels aligned across cards | Order cards that are nested grids with `setColumns("subgrid")`, so the values in all cards start at the same position. |
| UC7 | Caption over a picture | A picture, a caption and a badge in one grid cell, aligned in it instead of positioned absolutely. |
| UC8 | Full-width images in an article | A fixed middle column keeps text readable while figures span the whole row. |

## Run

```
./mvnw -pl common install -DskipTests
./mvnw -pl css-grid spring-boot:run
```

Open <http://localhost:8080/>.
