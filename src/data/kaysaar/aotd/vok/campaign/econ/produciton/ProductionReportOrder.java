package data.kaysaar.aotd.vok.campaign.econ.produciton;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/** Prepare the Intel report's stable row order without retaining a market or history entry. */
final class ProductionReportOrder {
    private final List<Integer> types;
    private List<Integer> order;
    private Runnable pending;

    ProductionReportOrder(List<Integer> types) {
        this.types = List.copyOf(types);
        pending = Jobs.submit(this.types, result -> {
            order = result;
            pending = null;
        });
    }

    List<Integer> resolve(List<Integer> current) {
        if (!types.equals(current)) {
            cancel();
            return sorted(current);
        }
        if (order == null) {
            cancel();
            order = sorted(types);
        }
        return order;
    }

    void cancel() {
        if (pending != null) pending.run();
        pending = null;
    }

    private static List<Integer> sorted(List<Integer> types) {
        return IntStream.range(0, types.size()).boxed()
                .sorted(Comparator.comparingInt(types::get)).toList();
    }

    private static final class Jobs {
        static Runnable submit(List<Integer> types, Consumer<List<Integer>> done) {
            try {
                if (xcore.XCoreJobs.apiVersion() != 1) return null;
                return xcore.XCoreJobs.trySubmit("aotd_vok", () -> sorted(types), done,
                        error -> done.accept(null)).<Runnable>map(job -> job::cancel).orElse(null);
            } catch (NoClassDefFoundError | NoSuchMethodError unavailable) {
                return null;
            }
        }
    }
}
