package data.kaysaar.aotd.vok.scripts.ui;

import com.fs.graphics.util.Fader;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.SettingsAPI;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/** Exercise the real AshLib faders without constructing the research, production or project UI. */
public final class TechnologySectionsTest {
    public interface Panel extends CustomPanelAPI { Fader getFader(); }

    private static <T> T mock(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static Panel panel() {
        Fader fader = new Fader();
        var pos = mock(PositionAPI.class, (proxy, method, args) -> switch (method.getName()) {
            case "inTL" -> proxy;
            case "getHeight", "getWidth" -> 600f;
            default -> throw new AssertionError(method);
        });
        return mock(Panel.class, (proxy, method, args) -> switch (method.getName()) {
            case "getFader" -> fader;
            case "addComponent", "getPosition" -> pos;
            case "createCustomPanel" -> panel();
            default -> throw new AssertionError(method);
        });
    }

    public static void main(String[] args) {
        Global.setSettings(mock(SettingsAPI.class, (proxy, method, values) -> switch (method.getName()) {
            case "createCustom" -> panel();
            case "getScreenWidth", "getScreenHeight" -> 1080f;
            default -> throw new AssertionError(method);
        }));
        var built = new ArrayList<String>();
        var buttons = new ArrayList<ButtonAPI>();
        var ui = new TechnologyCoreUI(800, 600) {
            @Override public void createButtonsAndMainPanels() {
                for (String name : List.of("Production", "Research", "Black Site Projects")) {
                    var button = mock(ButtonAPI.class, (proxy, method, values) -> switch (method.getName()) {
                        case "isEnabled" -> !name.startsWith("Black");
                        case "getText" -> name;
                        case "equals" -> proxy == values[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        default -> throw new AssertionError(method);
                    });
                    buttons.add(button);
                    registerSection(button, key -> {
                        built.add(name);
                        panelMap.put(key, panel());
                    });
                }
            }
            @Override public void playSound(Object data) {}
        };
        ui.init("research", null);
        assert built.equals(List.of("Research"));
        var research = (Panel) ui.panelMap.get(buttons.get(1));
        assert research.getFader().isFadedIn();
        ui.resetCurrentPlugin(buttons.get(0));
        assert research.getFader().isFadedOut();
        ui.resetCurrentPlugin(buttons.get(1));
        ui.resetCurrentPlugin(buttons.get(2));
        assert ui.getCurrentlyChosen() == buttons.get(1);
        assert built.equals(List.of("Research", "Production"));
        ui.clearUI(false);
        assert ui.panelMap.isEmpty();
        ui.init("black site projects", null);
        assert built.equals(List.of("Research", "Production", "Production"));
    }
}
