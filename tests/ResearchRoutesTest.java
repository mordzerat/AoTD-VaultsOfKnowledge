package data.kaysaar.aotd.vok.ui.research;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.GameState;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.SettingsAPI;
import com.fs.starfarer.api.campaign.SectorAPI;
import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Card;
import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Point;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Run with -ea. Pass "jobs" to exercise the real xCORE campaign script. */
public final class ResearchRoutesTest {
    private static EveryFrameScript frame;

    private static List<Card> tree(float x) {
        return List.of(new Card(0, "base", x, 0, null),
                new Card(1, "branch", x + 620, 180, List.of("base")),
                new Card(2, "direct", x + 620, 0, List.of("base")));
    }

    public static void main(String[] args) throws Exception {
        var requirements = new ArrayList<>(Arrays.asList("base", "base", "child", null, "", "absent"));
        var child = new Card(1, "child", 620, 0, requirements);
        requirements.clear();
        var cards = List.of(child, new Card(0, "base", 0, 0, null));
        var local = new ResearchRoutes(cards, false).wires();
        assert local.size() == 1;
        assert local.get(0).parent() == 0 && local.get(0).child() == 1;
        assert local.get(0).path().equals(List.of(new Point(400, 65), new Point(620, 65)));
        assert new ResearchRoutes(cards, true).wires() == local;
        assert new ResearchRoutes(tree(0), true).wires().size() == 2 : "missing or inactive API";
        var nodes = new ArrayList<>(List.of(
                new ResearchPlan.Node("aotd_vok", 1, "next", 0, 1, List.of("base")),
                new ResearchPlan.Node("aotd_vok", 0, "base", 1, 0, List.of()),
                new ResearchPlan.Node("another", 1, "last", 0, 3, List.of())));
        var inputPlan = new ResearchPlan.Input(nodes, List.of("aotd_vok", "another"),
                1500f, 1f, 400f, 130f, 220f, 50f);
        nodes.clear();
        var layout = ResearchPlan.build(inputPlan);
        var main = layout.trees().get("aotd_vok");
        assert main.eras().get(0).indices().equals(List.of(1));
        assert main.eras().get(0).maxColumn() == 1 && main.eras().get(0).maxRow() == 0;
        assert main.eras().get(1).maxColumn() == 0 && main.eras().get(1).maxRow() == 1;
        assert main.cards().get(0).x() == 640 && main.cards().get(1).x() == 1300;
        assert main.cards().get(1).y() == 420 && layout.totalHeight() == 800;
        assert layout.totalWidth() == 2270 && main.width() == 1990;
        var narrow = new ResearchPlan.Input(inputPlan.nodes(), inputPlan.mods(),
                400f, 1f, 400f, 130f, 220f, 50f);
        assert ResearchPlan.resolve(narrow).trees().get("aotd_vok").top() > main.top();
        assert ResearchPlan.resolve(inputPlan).equals(layout);
        ResearchPlan.reset();
        if (args.length == 0) return;

        installCampaign();
        System.setProperty("xcore.status", "off: standalone Jobs API test");
        var plugin = new xcore.XCorePlugin();
        plugin.onGameLoad(true);
        frame.advance(0);
        ResearchPlan.prepare(inputPlan);
        ResearchPlan.prepare(inputPlan);
        for (int i = 0; i < 200 && !ResearchPlan.prepared(inputPlan); i++) {
            frame.advance(0);
            Thread.sleep(1);
        }
        assert ResearchPlan.prepared(inputPlan);
        var early = ResearchRoutes.open(main.cards(), true);
        for (int i = 0; i < 2000 && early.wires().isEmpty(); i++) {
            frame.advance(0);
            Thread.sleep(1);
        }
        assert !early.wires().isEmpty();
        assert early.wires().equals(ResearchTreeRouter.route(main.cards()));
        assert ResearchRoutes.open(main.cards(), true).wires() == early.wires();
        ResearchPlan.prepare(narrow);
        assert ResearchPlan.resolve(inputPlan).equals(layout) : "wrong viewport";
        ResearchPlan.reset();
        ResearchRoutes.reset();
        var closed = new ResearchRoutes(tree(1), true);
        closed.close();
        var input = new ArrayList<>(tree(2));
        var active = new ResearchRoutes(input, true);
        input.clear();
        assert active.wires().isEmpty() : "expected deferred delivery";
        for (int i = 0; i < 2000 && active.wires().isEmpty(); i++) {
            frame.advance(0);
            Thread.sleep(1);
        }
        assert closed.wires().isEmpty();
        assert active.wires().equals(ResearchTreeRouter.route(tree(2)));
        assert new ResearchRoutes(tree(2), true).wires() == active.wires();

        var interrupted = new ResearchRoutes(tree(3), true);
        plugin.onDevModeF8Reload();
        interrupted.checkCancellation();
        assert interrupted.wires().equals(ResearchTreeRouter.route(tree(3)));
        frame.advance(0);
        for (int i = 0; i < 8; i++) {
            xcore.XCoreJobs.trySubmit("aotd_vok", () -> 1, n -> {}, e -> {}).orElseThrow();
        }
        assert new ResearchRoutes(tree(4), true).wires().size() == 2 : "queue full";
    }

    private static void installCampaign() {
        var loader = SettingsAPI.class.getClassLoader();
        Thread game = Thread.currentThread();
        Global.setSettings((SettingsAPI) Proxy.newProxyInstance(loader, new Class<?>[]{SettingsAPI.class},
                (proxy, method, args) -> {
                    assert Thread.currentThread() == game;
                    return switch (method.getName()) {
                        case "getCurrentState" -> GameState.CAMPAIGN;
                        case "getGameVersion" -> "0.98.5a-RC10";
                        case "getInt" -> 0;
                        case "getBoolean" -> true;
                        default -> throw new AssertionError(method);
                    };
                }));
        Global.setSector((SectorAPI) Proxy.newProxyInstance(loader, new Class<?>[]{SectorAPI.class},
                (proxy, method, args) -> {
                    assert Thread.currentThread() == game;
                    if (method.getName().equals("addTransientScript")) frame = (EveryFrameScript) args[0];
                    else if (!method.getName().equals("removeTransientScriptsOfClass")) throw new AssertionError(method);
                    return null;
                }));
    }
}
