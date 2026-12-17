package com.example.upgrade;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.browserless.internal.MockVaadin;
import com.vaadin.browserless.mocks.MockedUI;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.internal.PendingJavaScriptInvocation;
import com.vaadin.flow.function.SerializableSupplier;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What travels with the user: the JSON round trip, the carry at the move, and
 * the browser store's handling.
 */
@ViewPackages
class CarriedStateTest extends BrowserlessTest {

    private static final String TYPE = "vaadin.upgrade.type";

    private final FakeAnnouncements announcements = new FakeAnnouncements();
    private final FakeRouting routing = new FakeRouting();
    private final FakeStore store = new FakeStore();
    private final DecidingHandler handler = new DecidingHandler();
    private final ManualScheduler scheduler = new ManualScheduler();
    private Upgrades upgrades;

    @BeforeEach
    void wire() {
        upgrades = new Upgrades(announcements, routing, store, handler,
                scheduler, scheduler.clock());
        upgrades.serviceInit(new ServiceInitEvent(VaadinService.getCurrent()));
    }

    // JSON round trip

    @Test
    void roundTripsStringNumberBooleanRecordAndList() {
        Draft draft = new Draft("Title", "First line\nSecond line");
        AfterUpgradeEvent event = arrivalWith(written(Map.of("string", "text",
                "int", 42, "double", 2.5, "boolean", true, "record", draft,
                "list", List.of("a", "b"), "records", List.of(draft))));

        assertThat(event.carried("string", String.class)).contains("text");
        assertThat(event.carried("int", Integer.class)).contains(42);
        assertThat(event.carried("double", Double.class)).contains(2.5);
        assertThat(event.carried("boolean", Boolean.class)).contains(true);
        assertThat(event.carried("record", Draft.class)).contains(draft);
        assertThat(event.carried("list", List.class))
                .contains(List.of("a", "b"));
        assertThat(event.carried("records", Draft[].class))
                .hasValueSatisfying(d -> assertThat(d).containsExactly(draft));
    }

    @Test
    void wrongTypeIsEmpty() {
        AfterUpgradeEvent event = arrivalWith(
                written(Map.of("record", new Draft("Title", "Notes"), "string",
                        "text", "list", List.of(1))));

        assertThat(event.carried("record", Integer.class)).isEmpty();
        assertThat(event.carried("string", Draft.class)).isEmpty();
        assertThat(event.carried("string", Integer.class)).isEmpty();
        assertThat(event.carried("list", Draft.class)).isEmpty();
    }

    @Test
    void garbageJsonIsEmpty() {
        AfterUpgradeEvent event = arrivalWith(
                Map.of("garbage", "{not json", "null", "null", "empty", ""));

        assertThat(event.carried("garbage", String.class)).isEmpty();
        assertThat(event.carried("garbage", Draft.class)).isEmpty();
        assertThat(event.carried("null", String.class)).isEmpty();
        assertThat(event.carried("empty", String.class)).isEmpty();
    }

    @Test
    void missingKeyIsEmpty() {
        AfterUpgradeEvent event = arrivalWith(
                written(Map.of("present", "text")));

        assertThat(event.carried("absent", String.class)).isEmpty();
    }

    @Test
    void unwritableValueIsSkipped() {
        Map<String, SerializableSupplier<?>> suppliers = new LinkedHashMap<>();
        suppliers.put("unwritable", Unwritable::new);
        suppliers.put("kept", () -> "text");

        try (LogCapture log = new LogCapture(CarriedState.class)) {
            Map<String, String> state = CarriedState.write(UI.getCurrent(),
                    suppliers);

            assertThat(state).containsOnlyKeys("kept");
            assertThat(log.warnings()).singleElement().asString()
                    .contains("unwritable value");
        }
    }

    // Carrying at the move

    @Test
    void supplierIsReadAtTheMove() {
        AtomicReference<String> value = new AtomicReference<>("before");
        handler.decision = event -> {
            event.carry("value", value::get);
            event.postpone();
        };
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));

        value.set("after");
        handler.postponed().proceed();

        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
        assertThat(store.saved).containsExactly(
                Map.of("value", "\"after\"", TYPE, "\"USER\""));
    }

    @Test
    void laterCarryUnderTheSameKeyReplacesTheEarlier() {
        handler.decision = event -> {
            event.carry("value", () -> "first");
            event.carry("value", () -> "second");
        };
        openUi();
        navigate(PlainView.class);

        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThat(store.saved).containsExactly(
                Map.of("value", "\"second\"", TYPE, "\"AUTO\""));
    }

    @Test
    void carryOfADiscardedAskIsNotSaved() {
        openUi();
        navigate(CarryingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        PostponingView view = navigate(PostponingView.class);

        view.postponed().proceed();

        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
        assertThat(store.saved).containsExactly(Map.of(TYPE, "\"USER\""));
    }

    @Test
    void nullSupplierResultIsNotCarried() {
        handler.decision = event -> {
            event.carry("null", () -> null);
            event.carry("kept", () -> "text");
        };
        openUi();
        navigate(PlainView.class);

        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
        assertThat(store.saved)
                .containsExactly(Map.of("kept", "\"text\"", TYPE, "\"AUTO\""));
    }

    @Test
    void nothingCarriedStillSavesTheType() {
        handler.decision = event -> event.carry("null", () -> null);
        openUi();
        navigate(PlainView.class);

        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
        assertThat(store.saved).containsExactly(Map.of(TYPE, "\"AUTO\""));
    }

    @Test
    void throwingSupplierDoesNotStopTheMove() {
        handler.decision = event -> {
            event.carry("broken", () -> {
                throw new IllegalStateException("supplier failure");
            });
            event.carry("kept", () -> "text");
        };
        openUi();
        navigate(PlainView.class);

        try (LogCapture log = new LogCapture(CarriedState.class)) {
            announce(upgradeIn(Duration.ofSeconds(30)));

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": supplier failure");
        }
        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
        assertThat(store.saved)
                .containsExactly(Map.of("kept", "\"text\"", TYPE, "\"AUTO\""));
    }

    @Test
    void errorInSupplierStillTellsTheBrowserToLeave() {
        handler.decision = event -> {
            event.carry("broken", () -> {
                throw new StackOverflowError("supplier error");
            });
            event.postpone();
        };
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThatThrownBy(() -> handler.postponed().proceed())
                .isInstanceOf(StackOverflowError.class)
                .hasMessage("supplier error");

        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
        assertThat(upgrades.activeUiCount()).isZero();
    }

    @Test
    void failingLeaveIsLoggedAsError() {
        routing.onLeave = type -> {
            throw new IllegalStateException("leave failure");
        };
        openUi();
        navigate(PlainView.class);

        try (LogCapture log = new LogCapture(UiUpgrade.class)) {
            announce(upgradeIn(Duration.ofSeconds(30)));

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": leave failure");
        }
        assertThat(upgrades.activeUiCount()).isZero();
    }

    @Test
    void carryUnderAReservedKeyIsIgnored() {
        handler.decision = event -> {
            event.carry("vaadin.upgrade.type", () -> "USER");
            event.carry("vaadin.upgrade.other", () -> "text");
            event.carry("kept", () -> "text");
        };
        openUi();
        navigate(PlainView.class);

        try (LogCapture log = new LogCapture(BeforeUpgradeEvent.class)) {
            announce(upgradeIn(Duration.ofSeconds(30)));

            assertThat(log.warnings()).hasSize(2).allSatisfy(
                    warning -> assertThat(warning).contains("reserved"));
        }
        assertThat(store.saved)
                .containsExactly(Map.of("kept", "\"text\"", TYPE, "\"AUTO\""));
    }

    @Test
    void reservedKeyIsNotReadableByViews() {
        AfterUpgradeEvent event = new AfterUpgradeEvent(UI.getCurrent(),
                UpgradeType.AUTO, CarriedState.withoutReserved(
                        Map.of(TYPE, "\"FORCED\"", "kept", "\"text\"")));

        assertThat(event.carried(TYPE, String.class)).isEmpty();
        assertThat(event.carried(TYPE, UpgradeType.class)).isEmpty();
        assertThat(event.carried("kept", String.class)).contains("text");
    }

    @Test
    void failingStoreDoesNotStopTheMove() {
        handler.decision = event -> event.carry("value", () -> "text");
        store.failing = true;
        openUi();
        navigate(PlainView.class);

        try (LogCapture log = new LogCapture(UiUpgrade.class)) {
            announce(upgradeIn(Duration.ofSeconds(30)));

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": store failure");
        }
        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
    }

    @Test
    void carryWithoutPostponeIsCarriedOnAutoMove() {
        handler.decision = event -> event.carry("value",
                () -> new Draft("Title", "Notes"));
        openUi();
        navigate(PlainView.class);

        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
        assertThat(store.saved).singleElement()
                .satisfies(state -> assertThat(
                        arrivalWith(state).carried("value", Draft.class))
                        .contains(new Draft("Title", "Notes")));
    }

    @Test
    void carryIsSavedOnForcedMove() {
        openUi();
        navigate(CarryingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));

        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDue();
        MockVaadin.runUIQueue();

        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);
        assertThat(store.saved).containsExactly(
                Map.of(CarryingView.KEY, "\"draft\"", TYPE, "\"FORCED\""));
    }

    @Test
    void saveHappensBeforeLeave() {
        List<String> order = new ArrayList<>();
        handler.decision = event -> event.carry("value", () -> {
            order.add("carry read");
            return "text";
        });
        openUi();
        navigate(PlainView.class);
        // The UI is released when it no longer counts: the count reported to
        // the announcements is already 0.
        announcements.onChange = count -> order
                .add((upgrades.activeUiCount() == 0 ? "released, " : "")
                        + "activeUisChanged(" + count + ")");
        store.onSave = () -> order.add("save");
        routing.onLeave = type -> order.add("leave");

        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThat(order).containsExactly("released, activeUisChanged(0)",
                "carry read", "save", "leave");
    }

    // The browser store, without a browser

    @Test
    void browserStoreSavesOneSessionStorageEntryBeforeReturning() {
        UI ui = UI.getCurrent();
        ui.getInternals().dumpPendingJavaScriptInvocations();
        Map<String, String> state = new LinkedHashMap<>();
        state.put("form.draft", "{\"title\":\"T\",\"notes\":\"N\"}");
        state.put("count", "3");

        new BrowserCarriedStateStore().save(ui, state);

        assertThat(ui.getInternals().dumpPendingJavaScriptInvocations())
                .singleElement().satisfies(invocation -> {
                    assertThat(invocation.getInvocation().getExpression())
                            .contains("sessionStorage.setItem($0, $1)");
                    List<Object> parameters = invocation.getInvocation()
                            .getParameters();
                    assertThat(parameters).first()
                            .isEqualTo("vaadin.upgrade.carried");
                    assertThat(CarriedState.MAPPER
                            .readValue((String) parameters.get(1), Map.class))
                            .isEqualTo(state);
                });
    }

    @Test
    void browserStoreLoadReadsAndRemovesTheEntry() {
        Map<String, String> state = Map.of("form.draft",
                "{\"title\":\"T\",\"notes\":\"N\"}", "count", "3");
        String stored = CarriedState.MAPPER.writeValueAsString(state);

        List<Map<String, String>> loaded = new ArrayList<>();
        PendingJavaScriptInvocation invocation = load(loaded::add);

        assertThat(invocation.getInvocation().getExpression())
                .contains("sessionStorage.getItem($0)")
                .contains("sessionStorage.removeItem($0)");
        assertThat(invocation.getInvocation().getParameters()).first()
                .isEqualTo("vaadin.upgrade.carried");
        invocation.complete(
                CarriedState.MAPPER.getNodeFactory().stringNode(stored));

        assertThat(loaded).containsExactly(state);
    }

    @Test
    void browserStoreLoadOfNothingIsEmpty() {
        List<Map<String, String>> loaded = new ArrayList<>();
        load(loaded::add).complete(CarriedState.MAPPER.nullNode());

        assertThat(loaded).containsExactly(Map.of());
    }

    @Test
    void browserStoreLoadOfGarbageIsEmpty() {
        var nodes = CarriedState.MAPPER.getNodeFactory();
        List<JsonNode> garbage = List.of(nodes.stringNode("{not json"),
                nodes.stringNode("[\"a\"]"), nodes.stringNode("\"text\""),
                nodes.stringNode("{\"count\":3}"),
                nodes.stringNode("{\"nested\":{\"a\":\"b\"}}"),
                nodes.numberNode(3),
                CarriedState.MAPPER.createObjectNode().put("key", "value"));
        List<Map<String, String>> loaded = new ArrayList<>();

        try (LogCapture log = new LogCapture(BrowserCarriedStateStore.class)) {
            garbage.forEach(node -> load(loaded::add).complete(node));

            assertThat(log.warnings()).isEmpty();
        }
        assertThat(loaded).hasSize(garbage.size())
                .allSatisfy(state -> assertThat(state).isEmpty());
    }

    @Test
    void browserStoreLoadFailureIsEmpty() {
        List<Map<String, String>> loaded = new ArrayList<>();
        PendingJavaScriptInvocation invocation = load(loaded::add);

        try (LogCapture log = new LogCapture(BrowserCarriedStateStore.class)) {
            invocation.completeExceptionally(CarriedState.MAPPER
                    .getNodeFactory().stringNode("SecurityError"));

            assertThat(log.warnings()).singleElement().asString()
                    .contains("SecurityError");
        }
        assertThat(loaded).containsExactly(Map.of());
    }

    private PendingJavaScriptInvocation load(
            Consumer<Map<String, String>> callback) {
        UI ui = UI.getCurrent();
        ui.getInternals().dumpPendingJavaScriptInvocations();
        new BrowserCarriedStateStore().load(ui, callback::accept);
        List<PendingJavaScriptInvocation> invocations = ui.getInternals()
                .dumpPendingJavaScriptInvocations();
        assertThat(invocations).hasSize(1);
        return invocations.getFirst();
    }

    private static Map<String, String> written(Map<String, Object> values) {
        Map<String, SerializableSupplier<?>> suppliers = new LinkedHashMap<>();
        values.forEach((key, value) -> suppliers.put(key, () -> value));
        return CarriedState.write(UI.getCurrent(), suppliers);
    }

    private static AfterUpgradeEvent arrivalWith(Map<String, String> state) {
        return new AfterUpgradeEvent(UI.getCurrent(), UpgradeType.AUTO, state);
    }

    private UI openUi() {
        MockVaadin.createUI(MockedUI::new, VaadinSession.getCurrent());
        return UI.getCurrent();
    }

    private void announce(@Nullable Upgrade upgrade) {
        announcements.pending.set(upgrade);
        runPendingSignalsTasks();
        roundTrip();
    }

    private Upgrade upgradeIn(Duration untilDeadline) {
        return new Upgrade("2.0", scheduler.now().plus(untilDeadline));
    }

    record Draft(String title, String notes) {
    }

    /** A value Jackson cannot write: reading its only property fails. */
    static final class Unwritable {
        public String getValue() {
            throw new IllegalStateException("unwritable value");
        }
    }

    /**
     * The app-wide handler, deciding as the test says; does not postpone by
     * default.
     */
    private static final class DecidingHandler implements UpgradeHandler {

        Consumer<BeforeUpgradeEvent> decision = event -> {
        };
        final List<PostponedUpgrade> postponements = new ArrayList<>();

        @Override
        public void beforeUpgrade(BeforeUpgradeEvent event) {
            decision.accept(event);
            if (event.isPostponed()) {
                postponements.add(event.postpone());
            }
        }

        PostponedUpgrade postponed() {
            return postponements.getLast();
        }
    }
}
