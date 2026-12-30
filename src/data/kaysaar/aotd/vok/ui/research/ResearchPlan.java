package data.kaysaar.aotd.vok.ui.research;

import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Card;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Geometry and source indices only. The game thread owns the options and builds the panels. */
record ResearchPlan(Map<String, Tree> trees, float totalWidth, float totalHeight) {
    record Node(String mod, int era, String id, int column, int row, List<String> parents) {
        Node {
            parents = parents == null ? List.of() : parents.stream().filter(p -> p != null && !p.isEmpty()).toList();
        }
    }
    record Input(List<Node> nodes, List<String> mods, float viewport, float maxScale,
                 float cardWidth, float cardHeight, float columnGap, float rowGap) {
        Input {
            nodes = List.copyOf(nodes);
            mods = List.copyOf(mods);
        }
    }
    record Era(int ordinal, float left, float stride, int maxColumn, int maxRow, List<Integer> indices) {}
    record Tree(List<Era> eras, float top, float height, float width, List<Card> cards) {}
    private record Ticket(Runnable cancel, BooleanSupplier done) {}

    private static Input key;
    private static ResearchPlan ready;
    private static Ticket ticket;

    /** Called once when Command opens. A rejected background request never forces work on an unopened tab. */
    static void prepare(Input input) {
        if (input.equals(key)) {
            if (ready != null) {
                warmDefault(ready);
                return;
            }
            if (ticket != null && !ticket.done.getAsBoolean()) return;
        }
        reset();
        key = input;
        ticket = Jobs.submit(input, result -> {
            if (key != input) return;
            ready = result;
            ticket = null;
            warmDefault(result);
        });
    }

    private static void warmDefault(ResearchPlan plan) {
        Tree tree = plan.trees.get("aotd_vok");
        if (tree != null) ResearchRoutes.prepare(tree.cards);
    }

    static void reset() {
        if (ticket != null) ticket.cancel.run();
        key = null;
        ready = null;
        ticket = null;
    }

    static ResearchPlan resolve(Input input) {
        if (prepared(input)) return ready;
        reset();
        key = input;
        ready = build(input);
        return ready;
    }

    static boolean prepared(Input input) {
        return ready != null && input.equals(key);
    }

    static ResearchPlan build(Input input) {
        Map<String, TreeMap<Integer, List<Integer>>> groups = new HashMap<>();
        for (int i = 0; i < input.nodes.size(); i++) {
            Node node = input.nodes.get(i);
            if (node.mod == null || node.era < 0) continue;
            groups.computeIfAbsent(node.mod, k -> new TreeMap<>())
                    .computeIfAbsent(node.era, k -> new ArrayList<>()).add(i);
        }
        float dx = input.cardWidth + input.columnGap;
        float dy = input.cardHeight + input.rowGap;
        Map<String, Tree> trees = new HashMap<>();
        float totalHeight = 25f;
        float totalWidth = 0f;
        for (var group : groups.entrySet()) {
            List<Era> eras = new ArrayList<>();
            float x = 20f;
            int lastRow = 0;
            for (var section : group.getValue().entrySet()) {
                int column = 0;
                int row = 0;
                for (int index : section.getValue()) {
                    Node node = input.nodes.get(index);
                    column = Math.max(column, node.column);
                    row = Math.max(row, node.row);
                }
                lastRow = Math.max(lastRow, row);
                float stride = column * dx + 3f * input.columnGap;
                eras.add(new Era(section.getKey(), x, stride, column, row, List.copyOf(section.getValue())));
                x += stride;
            }
            float width = x + 30f;
            float zoom = Math.min(input.maxScale, input.viewport / Math.max(input.viewport, width));
            float top = Math.max(240f, 20f + (TechTreeEraArea.HEADER_HEIGHT_PX + 14f) / Math.max(0.01f, zoom));
            float height = top - 20f + lastRow * dy + input.cardHeight + 100f;
            List<Card> cards = new ArrayList<>();
            for (Era era : eras) {
                for (int index : era.indices) {
                    Node node = input.nodes.get(index);
                    cards.add(new Card(cards.size(), node.id, era.left + dx * node.column,
                            top + dy * node.row, node.parents));
                }
            }
            trees.put(group.getKey(), new Tree(List.copyOf(eras), top, height, width, List.copyOf(cards)));
            if (input.mods.contains(group.getKey())) {
                totalHeight = Math.max(totalHeight, lastRow * dy + input.cardHeight * 2f);
                totalWidth += x - 20f - eras.size() * input.columnGap * 0.5f;
            }
        }
        return new ResearchPlan(Map.copyOf(trees), totalWidth, totalHeight);
    }

    private static final class Jobs {
        static Ticket submit(Input input, Consumer<ResearchPlan> done) {
            try {
                if (xcore.XCoreJobs.apiVersion() != 1) return null;
                return xcore.XCoreJobs.trySubmit("aotd_vok", () -> build(input), done, ignored -> {})
                        .map(job -> new Ticket(job::cancel, job::isDone)).orElse(null);
            } catch (NoClassDefFoundError | NoSuchMethodError unavailable) {
                return null;
            }
        }
    }
}
