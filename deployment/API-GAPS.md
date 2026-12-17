# Deployment without downtime — API gaps

Flow has no concept of a deployment today, so no use case of this module can
be built on Vaadin API alone. Until it can, the views run on a stand-in: the
package `com.example.upgrade`, ported from the prototype
[heruan/vaadin-clustering](https://github.com/heruan/vaadin-clustering). Each
class of the stand-in names the entry below that it stands in for. When Flow
gets the API, the module switches to it and deletes its own code for it; the
module is done when the package is empty and every view still works.

The stand-in uses only public Flow API (`PackageImportsTest` checks this), so
every entry is about something that is missing, not about something internal
the module had to reach into.

## 1. No way to learn that a newer version is live, and no hooks for it

**Where it bites:** every use case / `Upgrade`, `UpgradeAnnouncements`,
`Upgrades`, `UiUpgrade`, `BeforeUpgradeObserver`, `AfterUpgradeObserver`,
`UpgradeHandler`, `PostponedUpgrade`
**Symptom:** an application can not be told that its users should move to a
newer version. `VaadinService` has listeners for session and UI init, session
destroy and service destroy only, and `ServiceDestroyEvent` fires after the
default executor is shut down. A view can not say "not now" and can not be
told that its user has just arrived after an update.
**Workaround used:** the stand-in engine. `Upgrades` is a
`VaadinServiceInitListener` that watches a signal of the pending upgrade,
asks the observers in each UI's active route chain (or the application-wide
`UpgradeHandler`), and moves the UI when nobody postpones, when the user
accepts, or at the deadline.
**Suggested API:** a value for a pending upgrade with an optional deadline, an
interface for where pending upgrades come from, before and after observers on
the route chain, an application-wide handler, and a forced move at the
deadline.
Upstream: https://github.com/vaadin/flow/issues/27984

## 2. No count of the live UIs of a service

**Where it bites:** every use case / `Upgrades.activeUiCount()`, shown in
`SimulatedUpdate`
**Symptom:** a deploy tool stops the old version when nobody is left on it.
Flow can not list UIs across sessions: `VaadinSession.getAllSessions` covers
one HTTP session.
**Workaround used:** `Upgrades` keeps its own registry from a UI init listener
and a detach listener, and counts the UIs that were not told to move and that
`VaadinService.isUIActive(UI)` still accepts.
**Suggested API:** a count of the UIs a service still serves, readable from
any thread, and a way to run a command on every live UI.
Upstream: https://github.com/vaadin/flow/issues/27985

## 3. No supported way to move a browser to another version

**Where it bites:** every use case / `UpgradeRouting`, `SessionRestartRouting`,
`SessionRestartFilter`
**Symptom:** moving a browser means dropping what pins it to the old version,
recording why it left, and reloading. `Page` has `reload()` but no cookie API,
and a push message or a background `UI.access` has no HTTP response to set a
cookie on.
**Workaround used:** the `UpgradeRouting` interface with three operations:
leave, recognise an arrival at UI init, clear the record. This app has one
version and no router, so its implementation marks the HTTP session and
reloads, and a servlet filter starts a new session on the next page request
and records the move in a cookie that lives 10 seconds. A tab opened or
reloaded within those 10 seconds is told about the update again.
**Suggested API:** the three operations as Flow API, with a default
implementation for a pin cookie whose name is configurable.
Upstream: https://github.com/vaadin/flow/issues/27988

## 4. No hooks to save unsaved work before a move and restore it after

**Where it bites:** not used by a view yet / `BeforeUpgradeEvent.carry`,
`AfterUpgradeEvent.carried`, `CarriedState`, `CarriedStateStore`,
`BrowserCarriedStateStore`
**Symptom:** a view with unsaved work can not save it before the reload and
get it back after.
**Workaround used:** the engine transports state for the view: `carry`
registers a supplier, the engine writes its value as JSON into the browser's
`sessionStorage` at the move and hands it to the view on arrival. The engine
calls the store at every move, also in UC1 where nothing is carried, so that
stale state can not come back after a later update. This is the prototype's
design, and it is not what the product requirements ask for: there, the
application saves to its own storage, under an identifier per view and tab,
and is told when saved work can be cleaned up. The use cases about drafts
decide which of the two the module keeps.
**Suggested API:** save, restore and cleanup hooks; a browser-storage helper
can be built on them.
Upstream: https://github.com/vaadin/flow/issues/27997

## 5. The tabs of a session can only move by force

**Where it bites:** UC1 with two tabs open / `UiUpgrade.moveSiblings`
**Symptom:** the pin belongs to the browser, so tabs can not move one by one.
The product requirements say that a move waits until every open tab is safe to
leave.
**Workaround used:** when one tab moves, the engine moves the other tabs of the
session along at once, with type `FORCED`. A user is moved out of a tab they
did not choose to leave.
**Suggested API:** a move decided per session: it happens when every UI of the
session is safe, when the user confirms, or at the deadline.
Upstream: https://github.com/vaadin/flow/issues/27996

## 6. No default update notice

**Where it bites:** UC1 / `NotifyingUpgradeHandler`, `UpgradeNotification`,
`Countdown`
**Symptom:** an application that adds the feature and changes nothing else
shows nothing to its users.
**Workaround used:** a plain notice with "Reload now" and "Later", the time
left when there is a deadline, a reminder button after "Later", and a message
after the reload. Its texts are hard-coded English, and it has no prompt for
unsaved changes.
**Suggested API:** a default handler that can be replaced or turned off, with
texts from `I18NProvider`.
Upstream: https://github.com/vaadin/flow/issues/27994

## 7. Nothing delivers an announcement to the application

**Where it bites:** every use case / `SimulatedAnnouncements`, `SimulatedUpdate`
**Symptom:** deploy tooling has no endpoint to tell the old version that a
newer one is live, to ask how many users are left, or to move the rest now.
**Workaround used:** none that a real deployment could use. The module
announces from a button, to the visitor's own session only, because the app
runs as one public instance.
**Suggested API:** a default implementation of the upgrade source over HTTP,
off until configured and protected by authentication.
Upstream: https://github.com/vaadin/flow/issues/27995

## 8. No Spring wiring

**Where it bites:** the whole module / `SimulationConfiguration`
**Symptom:** the application assembles the engine by hand: four beans and the
choice of the handler.
**Workaround used:** a `@Configuration` class that creates the engine from the
announcements, routing, store and handler beans, with the default notice when
the application has no `UpgradeHandler` bean.
**Suggested API:** Spring Boot auto-configuration, and a configuration class to
import in plain Spring.
Upstream: https://github.com/vaadin/flow/issues/27991

## 9. No public JSON mapper

**Where it bites:** `CarriedState.MAPPER`
**Symptom:** state carried across a move is written as JSON. Flow's configured
Jackson mapper is `com.vaadin.flow.internal.JacksonUtils.getMapper()`, in an
internal package.
**Workaround used:** the stand-in creates its own `JsonMapper`.
**Suggested API:** none needed if the hooks of entry 4 leave the format to the
application.

## 10. No test helper for an update

**Where it bites:** every test of the module / `FakeAnnouncements`,
`FakeRouting`, `FakeStore`, `ManualScheduler`, `MockSessions`
**Symptom:** a browserless test can not announce an update, let its deadline
pass, or open a view as after the reload. The engine tests use fakes for the
three seams and a scheduler they drive by hand. The view tests click the
simulation's buttons, and can not follow the reload into the new session.
**Workaround used:** the fakes in the module's test sources. The reload, the
new session and the message on arrival were checked in a browser.
**Suggested API:** in a browserless test: announce an update with or without a
deadline, let the deadline pass, and open the view again as after a reload.
Upstream: https://github.com/vaadin/flow/issues/27990
