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
        if (args.length == 0) return;

        installCampaign();
        var plugin = new xcore.XCorePlugin();
        plugin.onGameLoad(true);
        frame.advance(0);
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
