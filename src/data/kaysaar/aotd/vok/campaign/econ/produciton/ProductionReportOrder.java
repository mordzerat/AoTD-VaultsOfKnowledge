package data.kaysaar.aotd.vok.campaign.econ.produciton;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/** Workers only see copied identifiers and numbers, never live specs or a market. */
final class ProductionReportOrder {
    record Item(String id, int type, int amount, int unitCost, boolean available) {}
    record Line(int index, int cost, int icons) {}
    private record Result(List<Integer> order, List<Line> lines) {}
    private final List<Item> items;
    private final List<Integer> types;
    private List<Integer> order;
    private List<Line> prepared;
    private Runnable pending;

    ProductionReportOrder(List<Integer> types) {
        this(types.stream().map(type -> new Item(null, type, 1, 0, true)).toList(), true);
    }

    ProductionReportOrder(List<Item> items, boolean enabled) {
        this.items = List.copyOf(items);
        types = this.items.stream().map(Item::type).toList();
        if (enabled && !items.isEmpty()) pending = Jobs.submit(this.items, types, this::publish);
    }

    private void publish(Result result) {
        pending = null;
        if (result == null) return;
        order = result.order;
        prepared = result.lines;
    }

    List<Line> lines() {
        resolve(types);
        return prepared;
    }

    private static Result plan(List<Item> items, List<Integer> types) {
        var order = sorted(types);
        var lines = new java.util.ArrayList<Line>();
        for (int index : order) {
            var item = items.get(index);
            if (!item.available || item.amount <= 0) continue;
            lines.add(new Line(index, item.unitCost * item.amount,
                    Math.min(item.amount, ProductionMonthlyHistoryManager.MAX_ICONS_PER_GROUP)));
        }
        return new Result(order, List.copyOf(lines));
    }

    List<Integer> resolve(List<Integer> current) {
        if (!types.equals(current)) {
            cancel();
            return sorted(current);
        }
        if (order == null) {
            cancel();
            publish(plan(items, types));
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
        static Runnable submit(List<Item> items, List<Integer> types, Consumer<Result> done) {
            try {
                if (xcore.XCoreJobs.apiVersion() != 1) return null;
                return xcore.XCoreJobs.trySubmit("aotd_vok", () -> plan(items, types), done,
                        error -> done.accept(null)).<Runnable>map(job -> job::cancel).orElse(null);
            } catch (NoClassDefFoundError | NoSuchMethodError unavailable) {
                return null;
            }
        }
    }
}
