package data.kaysaar.aotd.vok.ui.research;

import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Card;
import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Wire;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** One immutable layout request per connector. Only the game thread publishes or reuses a result. */
final class ResearchRoutes {
    private record Pending(Runnable cancel, BooleanSupplier cancelled) {}

    // Only the campaign thread touches these. Never cache panels, specs or a sector.
    private static final LinkedHashMap<List<Card>, List<Wire>> layouts = new LinkedHashMap<>(4, 0.75f, true);
    private static ResearchRoutes warming;
    private final List<Card> cards;
    private List<Wire> wires = List.of();
    private Pending pending;
    private boolean closed;

    ResearchRoutes(List<Card> input, boolean enabled) {
        this(input, enabled, false);
    }

    private ResearchRoutes(List<Card> input, boolean enabled, boolean speculative) {
        cards = List.copyOf(input);
        List<Wire> cached = layouts.get(cards);
        if (cached != null) {
            wires = cached;
            return;
        }
        if (enabled && cards.size() > 1) {
            pending = Jobs.submit(cards, this::publish, this::failed);
            if (pending != null) return;
        }
        if (!speculative) routeLocally();
    }

    static void prepare(List<Card> cards) {
        if (cards.size() < 2 || layouts.get(cards) != null) return;
        if (warming != null) {
            if (warming.cards.equals(cards) && !warming.pending.cancelled.getAsBoolean()) return;
            warming.close();
        }
        var attempt = new ResearchRoutes(cards, true, true);
        warming = attempt.pending == null ? null : attempt;
    }

    // The live connector takes ownership even if its job has not finished yet.
    static ResearchRoutes open(List<Card> cards, boolean enabled) {
        if (enabled && warming != null && warming.cards.equals(cards)) {
            ResearchRoutes current = warming;
            warming = null;
            if (!current.pending.cancelled.getAsBoolean()) return current;
            current.close();
        }
        return new ResearchRoutes(cards, enabled);
    }

    static void reset() {
        if (warming != null) warming.close();
        layouts.clear();
    }

    private void failed() {
        if (warming == this) close();
        else routeLocally();
    }

    List<Wire> wires() {
        return wires;
    }

    void checkCancellation() {
        // A scope change or dev reload can cancel a job without a callback.
        if (pending != null && pending.cancelled.getAsBoolean()) routeLocally();
    }

    private void routeLocally() {
        if (!closed) publish(ResearchTreeRouter.route(cards));
    }

    private void publish(List<Wire> result) {
        if (closed) return;
        pending = null;
        wires = result;
        if (warming == this) warming = null;
        layouts.put(cards, result);
        if (layouts.size() > 4) layouts.remove(layouts.keySet().iterator().next());
    }

    void close() {
        if (warming == this) warming = null;
        closed = true;
        if (pending != null) pending.cancel.run();
        pending = null;
    }

    /** Keep optional xCORE types outside the connector and its public signatures. */
    private static final class Jobs {
        static Pending submit(List<Card> cards, Consumer<List<Wire>> success, Runnable fallback) {
            try {
                if (xcore.XCoreJobs.apiVersion() != 1) return null;
                return xcore.XCoreJobs.trySubmit("aotd_vok", () -> ResearchTreeRouter.route(cards),
                        success, error -> fallback.run())
                        .map(job -> new Pending(job::cancel, job::isCancelled)).orElse(null);
            } catch (NoClassDefFoundError | NoSuchMethodError unavailable) {
                return null;
            }
        }
    }
}
