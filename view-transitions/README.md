# View Transitions — use cases

A standalone Spring Boot demo of `UI#enableViewTransition()` in Vaadin Flow.
The method asks the browser to apply the changes of the current server response
inside a [view transition](https://developer.mozilla.org/en-US/docs/Web/API/View_Transition_API),
so a server-driven change can animate instead of appearing at once. CSS decides
how it animates: `view-transition-name` and `view-transition-class` on the
elements, and the `::view-transition-*` pseudo-elements.

The API is not released yet. This module builds against the snapshot of
[vaadin/flow#24816](https://github.com/vaadin/flow/pull/24816)
(`25.5.wrap-server-updates-in-view-transition-SNAPSHOT`, pinned in `pom.xml`).
It is experimental: `src/main/resources/vaadin-featureflags.properties` turns on
the `viewTransitions` feature flag, without which the method throws. Browsers
without the View Transitions API, such as Safari 17 and Firefox before 144,
apply the changes without animation.

`styles.css` turns the animations off for users who ask for reduced motion.
Where the API falls short is recorded in [API-GAPS.md](API-GAPS.md).

| # | View | What it shows |
| - | ---- | ------------- |
| UC1 | Reorder a list | Sorting a task list slides each row to its new place. Every row has its own `view-transition-name`. An "Animate" checkbox shows the jump without the transition. |
| UC2 | Add and remove items | New inbox messages slide in from the top, archived ones shrink away, and the other rows make room. One `view-transition-class` styles all rows. |
| UC3 | Expand a card | A product card's picture and name morph into a detail panel and back, because the panel gives them the card's names. |
| UC4 | Animated navigation | A three-route checkout slides forward or back, also with the browser's back button. The shared layout asks for the transition in `beforeEnter` and sets the direction for the CSS. |
| UC5 | Animate pushed updates | A background job updates a scoreboard. A signal effect asks for the transition, so the pushed reordering animates. |
| UC6 | Switch the color scheme | Switching light and dark cross-fades, or reveals the new scheme in a circle growing from the clicked button. |
| UC7 | Sort a Grid | Sorting a `Grid` only cross-fades the whole grid: its rows can not be named. Shows the gap rather than a solution. |

## Run

```
./mvnw -pl common install -DskipTests
./mvnw -pl view-transitions spring-boot:run
```

Open <http://localhost:8080/> in a browser that supports view transitions
(Chrome or Edge 111+, Safari 18+, Firefox 144+).
