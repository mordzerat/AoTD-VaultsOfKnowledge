package data.kaysaar.aotd.vok.ui.research;

import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Card;
import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Wire;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** One immutable layout request per connector. Only the game thread publishes or reuses a result. */
final class ResearchRoutes {
    private record Layout(List<Card> cards, List<Wire> wires) {}
    private record Pending(Runnable cancel, BooleanSupplier cancelled) {}

    // Reopening the command tab usually presents exactly the same tree.
    // Keep only one layout. It contains no panels, specs or campaign objects.
    private static Layout last;
    private final List<Card> cards;
    private List<Wire> wires = List.of();
    private Pending pending;
    private boolean closed;

    ResearchRoutes(List<Card> input, boolean enabled) {
        cards = List.copyOf(input);
        if (last != null && last.cards.equals(cards)) {
            wires = last.wires;
            return;
        }
        if (enabled && cards.size() > 1) {
            pending = Jobs.submit(cards, this::publish, this::routeLocally);
            if (pending != null) return;
        }
        routeLocally();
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
        last = new Layout(cards, result);
    }

    void close() {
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
