package data.kaysaar.aotd.vok.ui.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.util.Pair;
import data.kaysaar.aotd.vok.scripts.research.AoTDMainResearchManager;
import data.kaysaar.aotd.vok.scripts.research.models.ResearchOption;
import data.kaysaar.aotd.vok.scripts.research.models.ResearchOptionEra;
import data.kaysaar.aotd.vok.ui.basecomps.ZoomPanelComponent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class ResearchZoomPanel extends ZoomPanelComponent {
    public String currentModID;
    public ArrayList<TechTreeEra>eras  = new ArrayList<>();
    private final Map<TechTreeEraArea, float[]> eraHeaderOverlays = new LinkedHashMap<>();
    public AoTDResearchNewPlugin plugin;

    public ArrayList<TechTreeEra> getEras() {
        return eras;
    }

    public ResearchZoomPanel(float width, float height, float trueWidth, float trueHeight, float currZoom, AoTDResearchNewPlugin plugin) {
        super(width, height, trueWidth, trueHeight,currZoom);

        this.plugin = plugin;
    }
    public void refresh(){
        for (TechTreeEra era : eras) {
            for (ResearchPanelComponent researchOptionPanel : era.getResearchOptionPanels()) {
                researchOptionPanel.refresh();
            }
        }
    }
    public String getCurrentModID() {
        return currentModID;
    }

    private static ResearchPlan.Input snapshot(List<ResearchOption> options, float width, float scale) {
        var nodes = new ArrayList<ResearchPlan.Node>(options.size());
        for (var option : options) {
            var spec = option.getSpec();
            if (option.Tier == null || spec == null || option.UiInfo == null) {
                nodes.add(new ResearchPlan.Node(null, -1, null, 0, 0, List.of()));
                continue;
            }
            nodes.add(new ResearchPlan.Node(option.modID, option.Tier.ordinal(), spec.getId(),
                    option.UiInfo.ColumnNumber, option.UiInfo.RowNumber, spec.getReqTechsToResearchFirst()));
        }
        return new ResearchPlan.Input(nodes, AoTDMainResearchManager.getInstance().getModIDsRepo(),
                width, scale, AoTDUiComp.WIDTH_OF_TECH_PANEL, AoTDUiComp.HEIGHT_OF_TECH_PANEL,
                AoTDUiComp.SEPERATOR_OF_COLUMNS, AoTDUiComp.SEPERATOR_OF_PANELS);
    }

    public static void prepare(float viewport) {
        if (viewport <= 0 || !Global.getSettings().getModManager().isModEnabled("xcore")) return;
        var options = AoTDMainResearchManager.getInstance().getManagerForPlayer().getResearchRepoOfFaction();
        ResearchPlan.prepare(snapshot(options, viewport, 1f));
    }

    public static void resetPlans() {
        ResearchPlan.reset();
        ResearchRoutes.reset();
    }

    public void createTechTree(String modId) {
        currentModID = modId;
        clearPanel();
        var options = AoTDMainResearchManager.getInstance().getManagerForPlayer().getResearchRepoOfFaction();
        // Resolve against a fresh snapshot: technology or viewport changes invalidate old indices.
        var plan = ResearchPlan.resolve(snapshot(options, width, maxScale));
        var tree = plan.trees().get(modId);
        float top = tree == null ? 240f : tree.top();
        if (tree != null) {
            var panels = new ArrayList<ResearchPanelComponent>(tree.cards().size());
            var eraTypes = ResearchOptionEra.values();
            for (var block : tree.eras()) {
                var live = new ArrayList<ResearchOption>(block.indices().size());
                for (int index : block.indices()) live.add(options.get(index));
                TechTreeEra eraSection = new TechTreeEra(live, this, block);
                var area = new TechTreeEraArea(eraTypes[block.ordinal()], block.stride(), tree.height(), top - 20f);
                addComponent(area, block.left() - 20f, 20f);
                eraHeaderOverlays.put(area, new float[]{block.left() - 20f, top, block.stride()});
                addComponent(eraSection, block.left(), top);
                for (var panel : eraSection.researchOptionPanels) {
                    panel.setAbsolutePanel(mainPanel);
                    panels.add(panel);
                }
                eras.add(eraSection);
            }
            addComponent(new ResearchTreeConnector(this, panels, tree.cards()), 0f, 0f);
        }
        sentToBottomComponentsOfClass(ResearchTreeConnector.class);
        sentToBottomComponentsOfClass(TechTreeEraArea.class);
        setMaxOffsets(tree == null ? 50 : (int) tree.width(), (int) (plan.totalHeight() + 5 + top), 1f);
        for (var area : eraHeaderOverlays.keySet()) area.setZoomRange(minScale, maxScale);
        setCurrScale(minScale);
        data.setCurrentOffsetX(0);
        data.setCurrentOffsetY(0);
    }

    public Pair<Float,Float> calculateWidthAndHeight() {
        var options = AoTDMainResearchManager.getInstance().getManagerForPlayer().getResearchRepoOfFaction();
        var plan = ResearchPlan.resolve(snapshot(options, width, maxScale));
        return new Pair<>(plan.totalWidth(), plan.totalHeight());
    }

    public void setCurrentModID(String currentModID) {
        this.currentModID = currentModID;
    }


    public void clearPanel(){
        eraHeaderOverlays.clear();
        removeComponentOfClass(TechTreeEraArea.class);
        removeComponentOfClass(ResearchTreeConnector.class);
        removeComponentOfClass(TechTreeEra.class);
        eras.clear();
    }
    public void clearUI(){
        eraHeaderOverlays.clear();
        removeComponentOfClass(ResearchTreeConnector.class);
        removeComponentOfClass(TechTreeEraArea.class);
        for (TechTreeEra era : eras) {
            for (ResearchPanelComponent researchOptionPanel : era.getResearchOptionPanels()) {
                researchOptionPanel.clearUI();
            }
            era.clearUI();
        }
        eras.clear();

    }
    public void blockButtonsFromHover() {
        for (TechTreeEra era : getEras()) {
            for (ResearchPanelComponent researchOptionPanel : era.getResearchOptionPanels()) {
                researchOptionPanel.setClickable(false);
            }
        }
    }
    public void unlockButtonsFromHover() {
        for (TechTreeEra era : getEras()) {
            for (ResearchPanelComponent researchOptionPanel : era.getResearchOptionPanels()) {
                researchOptionPanel.setClickable(true);
            }
        }
    }

    public ArrayList<ResearchOption> getResearchOptionsFromCertainEraAndMod(ResearchOptionEra era, String modID){
        ArrayList<ResearchOption> eraOptions = new ArrayList<>();
        for (ResearchOption allResearchOption : AoTDMainResearchManager.getInstance().getManagerForPlayer().getResearchRepoOfFaction()) {
            if(allResearchOption.Tier == era&&allResearchOption.modID.equals(modID)){
                eraOptions.add(allResearchOption);
            }
        }
        return eraOptions;
    }
    public ArrayList<ResearchPanelComponent> getParentComponents(ResearchPanelComponent component){
        ArrayList<ResearchPanelComponent> parents = new ArrayList<>();
        for (String s : component.spec.getReqTechsToResearchFirst()) {
            for (TechTreeEra era : eras) {
                for (ResearchPanelComponent researchOptionPanel : era.getResearchOptionPanels()) {
                    if(researchOptionPanel.spec.getId().equals(s)){
                        parents.add(researchOptionPanel);
                    }
                }
            }
        }
        parents.sort(Comparator.comparing(
                x -> !AoTDMainResearchManager.getInstance().isResearchedForPlayer(x.spec.getId())
        ));
        return parents;
    }

    @Override
    public void renderBelow(float alphaMult) {
        // Era background panels render underneath the technology boxes.
    }

    public void render(float alphaMult) {
        if (mainPanel == null || data == null || alphaMult <= 0f) return;
        com.fs.starfarer.api.ui.PositionAPI pos = mainPanel.getPosition();
        float rootX = pos.getX();
        float rootTop = pos.getY() + pos.getHeight();
        float zoom = currScale;
        float offsetX = data.getCurrentOffsetX();
        float offsetY = data.getCurrentOffsetY();
        for (Map.Entry<TechTreeEraArea, float[]> header : eraHeaderOverlays.entrySet()) {
            TechTreeEraArea area = header.getKey();
            float[] world = header.getValue();
            float x = rootX + (world[0] + offsetX) * zoom;
            float techRowTop = rootTop - (world[1] - offsetY) * zoom;
            float headerTop = techRowTop + TechTreeEraArea.HEADER_TO_TECH_GAP_PX
                    + TechTreeEraArea.HEADER_HEIGHT_PX;
            float w = world[2] * zoom;
            area.drawViewportHeader(x, headerTop, w, zoom, alphaMult);
        }
    }
}

