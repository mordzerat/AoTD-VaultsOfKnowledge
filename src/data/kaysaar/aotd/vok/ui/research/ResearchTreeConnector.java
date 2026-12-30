package data.kaysaar.aotd.vok.ui.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ui.PositionAPI;
import data.kaysaar.aotd.vok.scripts.research.AoTDMainResearchManager;
import data.kaysaar.aotd.vok.ui.basecomps.ResizableComponent;
import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Card;
import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Point;
import data.kaysaar.aotd.vok.ui.research.ResearchTreeRouter.Wire;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Draws prerequisite connections, anchored to the live cards at the current zoom. */
public class ResearchTreeConnector extends ResizableComponent {
    private static final float LINE_WIDTH_PX = 1.5f;
    private static final float LINE_ALPHA = 0.80f;
    private static final float COLOR_CHANNEL_MAX = 255f;
    private static final Color RESEARCHED_COLOR = new Color(210, 138, 7);

    private final ResearchZoomPanel tree;
    private final List<ResearchPanelComponent> panels = new ArrayList<>();
    private final ResearchRoutes routes;

    public ResearchTreeConnector(ResearchZoomPanel tree, Map<ResearchPanelComponent, float[]> nodePositions) {
        this.tree = tree;
        componentPanel = Global.getSettings().createCustom(1f, 1f, this);
        List<Card> cards = new ArrayList<>();
        if (nodePositions != null) {
            nodePositions.forEach((panel, position) -> {
                if (panel == null || panel.spec == null || position == null || position.length < 2) return;
                cards.add(new Card(panels.size(), panel.spec.getId(), position[0], position[1],
                        panel.spec.getReqTechsToResearchFirst()));
                panels.add(panel);
            });
        }
        routes = ResearchRoutes.open(cards, Global.getSettings().getModManager().isModEnabled("xcore"));
    }

    ResearchTreeConnector(ResearchZoomPanel tree, List<ResearchPanelComponent> livePanels, List<Card> cards) {
        this.tree = tree;
        componentPanel = Global.getSettings().createCustom(1f, 1f, this);
        panels.addAll(livePanels);
        routes = ResearchRoutes.open(cards, Global.getSettings().getModManager().isModEnabled("xcore"));
    }

    @Override
    public void advance(float amount) {
        routes.checkCancellation();
    }

    @Override
    public void clearUI() {
        routes.close();
        super.clearUI();
    }

    @Override
    public void renderBelow(float alphaMult) {
        if (routes.wires().isEmpty() || alphaMult <= 0f || tree.getPluginPanel() == null) return;

        PositionAPI canvas = tree.getPluginPanel().getPosition();
        float zoom = tree.currScale;
        float originX = canvas.getX() + tree.data.getCurrentOffsetX() * zoom;
        float originY = canvas.getY() + canvas.getHeight() + tree.data.getCurrentOffsetY() * zoom;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_LINE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_HINT_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
            GL11.glLineWidth(LINE_WIDTH_PX);

            for (Wire edge : routes.wires()) {
                Color color = getColor(panels.get(edge.parent()));
                GL11.glColor4f(color.getRed() / COLOR_CHANNEL_MAX,
                        color.getGreen() / COLOR_CHANNEL_MAX,
                        color.getBlue() / COLOR_CHANNEL_MAX,
                        Math.min(1f, alphaMult * LINE_ALPHA));
                drawWire(edge, originX, originY, zoom);
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private void drawWire(Wire edge, float originX, float originY, float zoom) {
        List<Point> path = edge.path();
        if (path.size() < 2 || zoom <= 0f) return;

        PositionAPI source = panels.get(edge.parent()).getComponentPanel().getPosition();
        PositionAPI target = panels.get(edge.child()).getComponentPanel().getPosition();
        float sourceX = source.getX() + source.getWidth();
        float targetX = target.getX();
        int last = path.size() - 1;

        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (int i = 0; i <= last; i++) {
            Point point = path.get(i);
            float x = originX + point.x() * zoom;
            if (i == 0) x = sourceX;
            else if (i == last) x = targetX;
            GL11.glVertex2f(x, originY - point.y() * zoom);
        }
        GL11.glEnd();
    }

    private Color getColor(ResearchPanelComponent parent) {
        AoTDMainResearchManager manager = AoTDMainResearchManager.getInstance();
        Color color = Color.WHITE;
        String id = parent.spec.getId();

        if (manager.getManagerForPlayer().haveResearched(id)) color = RESEARCHED_COLOR;
        if (manager.getManagerForPlayer().getCurrentFocus() != null
                && id.equals(manager.getManagerForPlayer().getCurrentFocus().getSpec().getId())) {
            color = Color.CYAN;
        }
        if (manager.getManagerForPlayer().getQueueManager().isInQueue(id)) {
            color = Color.CYAN.darker();
        }
        return color;
    }
}
