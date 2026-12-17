# Deployment without downtime — use cases

A standalone Spring Boot demo of deploying a new version of a Vaadin Flow
application while people use it: users are told that an update is ready, and
each one is moved with a page reload at a moment when they lose nothing.

Vaadin has no API for this yet. The views run on a stand-in, the package
`com.example.upgrade`, and [API-GAPS.md](API-GAPS.md) records what Flow would
need so that the stand-in can be deleted.

| # | View | What it shows |
| - | ---- | ------------- |
| UC1 | No custom configuration | A view with no code for updates gets the application-wide default: a notice with "Reload now" and "Later", a reload at the deadline, and a message after the reload. The reload opens the same view in a new session, so a note typed into the view is lost. |

## How an update is simulated

The app runs as one instance, so nothing is really deployed. Every view has a
"Simulate an update" area:

- A button announces an update, with a deadline of 30 seconds or without one,
  to the tabs of the visitor's own browser session only.
- From there the engine runs as it would in production: it asks the view or
  the application-wide default, and moves the tab when the user accepts or the
  deadline passes. The other tabs of the session move along.
- Moving marks the HTTP session and reloads the page. A servlet filter ends
  the marked session on the next page request, so the page loads in a new
  session, as on another version.

A use case that needs two real versions (a rollback, a browser that comes back
after the old version is gone, keeping the login) is not part of this module.

## Run

```
./mvnw -pl common install -DskipTests
./mvnw -pl deployment spring-boot:run
```

Open <http://localhost:8080/>.
