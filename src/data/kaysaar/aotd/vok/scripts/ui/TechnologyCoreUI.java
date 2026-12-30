package data.kaysaar.aotd.vok.scripts.ui;

import ashlib.data.plugins.coreui.CommandTabMemoryManager;
import ashlib.data.plugins.coreui.CommandUIPlugin;
import ashlib.data.plugins.ui.plugins.UILinesRenderer;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.*;

import data.kaysaar.aotd.vok.scripts.research.AoTDMainResearchManager;
import data.kaysaar.aotd.vok.scripts.specialprojects.BlackSiteProjectManager;

import data.kaysaar.aotd.vok.ui.UIData;
import data.kaysaar.aotd.vok.ui.customprod.ProductionMainPanel;
import data.kaysaar.aotd.vok.ui.research.AoTDResearchNewPlugin;
import data.kaysaar.aotd.vok.ui.research.ResearchTreeConnector;
import data.kaysaar.aotd.vok.ui.specialprojects.SpecialProjectUIManager;
import org.lwjgl.input.Keyboard;

import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import static data.kaysaar.aotd.vok.scripts.specialprojects.BlackSiteProjectManager.memflagBlacksite;

public class TechnologyCoreUI extends CommandUIPlugin {
    AoTDResearchNewPlugin pluginResearch = null;
    ProductionMainPanel productionMainPanel = null;
    SpecialProjectUIManager specialProjectUIManager = null;
    boolean pausedMusic = true;
    private final Map<ButtonAPI, Consumer<ButtonAPI>> sections = new LinkedHashMap<>();
    private ButtonAPI defaultSection;

    public TechnologyCoreUI(float width, float height) {
        super(width, height);
    }

    public HashMap<ButtonAPI, CustomPanelAPI> getPanelMap() {
        return panelMap;
    }

    @Override
    public boolean doesPlayCustomSound() {
        return true;
    }

    public CustomPanelAPI getMainPanel() {
        return mainPanel;
    }

    public void init(String panelToShowcase, Object data) {

        this.panelForPlugins = mainPanel.createCustomPanel(mainPanel.getPosition().getWidth(), mainPanel.getPosition().getHeight() - 45, null);
        if (panelToShowcase == null) {
            panelToShowcase = "production";
        }

        UIData.WIDTH = panelForPlugins.getPosition().getWidth();
        UIData.HEIGHT = panelForPlugins.getPosition().getHeight();
        createButtonsAndMainPanels();

        ButtonAPI selected = defaultSection;
        for (ButtonAPI button : sections.keySet()) {
            if (button.isEnabled() && button.getText().toLowerCase().contains(panelToShowcase)) {
                selected = button;
                break;
            }
        }
        showSection(selected);
        mainPanel.addComponent(panelForPlugins).inTL(0, 35);
    }

    void registerSection(ButtonAPI button, Consumer<ButtonAPI> create) {
        if (sections.isEmpty()) defaultSection = button;
        sections.put(button, create);
    }

    // Only attach a section the first time it is shown. Keep its scroll and input state
    // when switching back, and let AshLib control the faders of attached panels.
    private void showSection(ButtonAPI button) {
        if (!panelMap.containsKey(button)) {
            sections.get(button).accept(button);
            panelForPlugins.addComponent(panelMap.get(button)).inTL(0, 0);
        }
        super.resetCurrentPlugin(button);
    }

    public void resetCurrentPlugin(ButtonAPI newButton) {
        if (!sections.containsKey(newButton) || !newButton.isEnabled()) return;
        showSection(newButton);
        playSound(newButton);
    }

    @Override
    public void clearUI() {
        if (pluginResearch != null) {
            pluginResearch.getZoomPanel().removeComponentOfClass(ResearchTreeConnector.class);
            pluginResearch = null;
        }
        if (productionMainPanel != null) productionMainPanel.clearUI();
        productionMainPanel = null;
        specialProjectUIManager = null;
        sections.clear();
        defaultSection = null;
        currentlyChosen = null;
        panelMap.clear();
        super.clearUI();
    }

    public void clearUI(boolean clearMusic) {
        clearUI();
        if(clearMusic){
            pauseSound();
        }

    }

    public void createButtonsAndMainPanels() {
        ButtonAPI research, megastructures, customProd,sp;
        this.buttonPanel = this.mainPanel.createCustomPanel(mainPanel.getPosition().getWidth(), 25, null);
        UILinesRenderer renderer = new UILinesRenderer(0f);
        CustomPanelAPI panelHelper = this.buttonPanel.createCustomPanel(490, 0.5f, renderer);
//        renderer.setPanel(panelHelper);
        TooltipMakerAPI buttonTooltip = buttonPanel.createUIElement(mainPanel.getPosition().getWidth(), 20, false);
        Color base, bg;
        base = Global.getSector().getPlayerFaction().getBaseUIColor();
        bg = Global.getSector().getPlayerFaction().getDarkUIColor();
        research = buttonTooltip.addButton("Research", pluginResearch, base, bg, Alignment.MID, CutStyle.TOP, 140, 20, 0f);
        customProd = buttonTooltip.addButton("Production", productionMainPanel, base, bg, Alignment.MID, CutStyle.TOP, 140, 20, 0f);

        sp = null;
        boolean hasBlackSite = AoTDMainResearchManager.getInstance().getManagerForPlayer().getAmountOfBlackSites() > 0;
        if (hasBlackSite) {
            Global.getSector().getPlayerMemoryWithoutUpdate().set(memflagBlacksite,true);
        }
        if(BlackSiteProjectManager.getInstance().canEngageInBlackSite()){
            sp = buttonTooltip.addButton("Black Site Projects", specialProjectUIManager, Global.getSector().getFaction(Factions.PIRATES).getBaseUIColor(), Global.getSector().getFaction(Factions.PIRATES).getDarkUIColor(), Alignment.MID, CutStyle.TOP, 210, 20, 0f);
            sp.setEnabled(hasBlackSite);
            if(!sp.isEnabled()){
                buttonTooltip.addTooltipTo(new TooltipMakerAPI.TooltipCreator() {
                    @Override
                    public boolean isTooltipExpandable(Object tooltipParam) {
                        return false;
                    }

                    @Override
                    public float getTooltipWidth(Object tooltipParam) {
                        return 300;
                    }

                    @Override
                    public void createTooltip(TooltipMakerAPI tooltip, boolean expanded, Object tooltipParam) {
                        tooltip.addPara("To access this section you need to have at least one functional %s",2f,Color.ORANGE,"Black Site");
                    }
                },sp, TooltipMakerAPI.TooltipLocation.BELOW,false);
            }
            sp.setShortcut(Keyboard.KEY_S,false);
        }
        else{
            sp = buttonTooltip.addButton("?????", specialProjectUIManager, base, bg, Alignment.MID, CutStyle.TOP, 210, 20, 0f);
            sp.setEnabled(false);

        }

        customProd.setShortcut(Keyboard.KEY_Q, false);
        research.setShortcut(Keyboard.KEY_R, false);
        customProd.getPosition().inTL(0, 0);
        research.getPosition().rightOfMid(customProd,1);
        sp.getPosition().rightOfMid(research,1);
        registerSection(customProd, this::insertCustomProdPanel);
        registerSection(research, this::insertNewResearchPanel);
        registerSection(sp, this::insertSpecialProjectPanel);
        buttonPanel.addUIElement(buttonTooltip).inTL(0, 0);
        buttonPanel.addComponent(panelHelper).inTL(0, 20);
        mainPanel.addComponent(buttonPanel).inTL(0, 10);

    }

    @Override
    public void positionChanged(PositionAPI position) {

    }

    @Override
    public void renderBelow(float alphaMult) {

    }

    @Override
    public void render(float alphaMult) {

    }

    public ButtonAPI getCurrentlyChosen() {
        return currentlyChosen;
    }

    @Override
    public String getTabStateId() {
        return "research & production";
    }

    @Override
    public void advance(float amount) {

        for (ButtonAPI button : sections.keySet()) {
            button.unhighlight();
            if (!button.isChecked()) continue;
            button.setChecked(false);
            if (button.isEnabled() && !button.equals(currentlyChosen)) {
                resetCurrentPlugin(button);
                CommandTabMemoryManager.getInstance().getTabStates().put(getTabStateId(), button.getText().toLowerCase());
            }
            break;
        }
        if (currentlyChosen != null) {
            currentlyChosen.highlight();
        }
    }

    @Override
    public void processInput(List<InputEventAPI> events) {

    }

    @Override
    public void buttonPressed(Object buttonId) {

    }

    private void insertCustomProdPanel(ButtonAPI tiedButton) {
        if (productionMainPanel == null) {
            productionMainPanel = new ProductionMainPanel(UIData.WIDTH, UIData.HEIGHT);
        }

        panelMap.put(tiedButton, productionMainPanel.getMainPanel());
    }

    private void insertNewResearchPanel(ButtonAPI tiedButton) {
        if (pluginResearch == null) {
            pluginResearch = new AoTDResearchNewPlugin(UIData.WIDTH-10, UIData.HEIGHT);
        }

        panelMap.put(tiedButton,pluginResearch.getMainPanel());
    }

    private void insertNewMegastructuresPanel(ButtonAPI tiedButton) {
//        if (pluginMega == null) {
//            pluginMega = new GPMegastructureMenu();
//            pluginMega.init(Global.getSettings().createCustom(UIData.WIDTH, UIData.HEIGHT, pluginMega));
//        }
//
//        panelMap.put(tiedButton, pluginMega.getMainPanel());
    }
    private void insertSpecialProjectPanel(ButtonAPI tiedButton) {
        if (specialProjectUIManager == null) {
            specialProjectUIManager = new SpecialProjectUIManager(UIData.WIDTH, UIData.HEIGHT);
        }

        panelMap.put(tiedButton, specialProjectUIManager.getMainPanel());
    }
    public void pauseSound() {
        Global.getSoundPlayer().pauseCustomMusic();
        Global.getSoundPlayer().restartCurrentMusic();
        pausedMusic = true;
    }

    @Override
    public void playSound(Object data) {
        playSoundButton((ButtonAPI) data);
    }

    public void playSoundButton(ButtonAPI button) {
        if (button.getText().toLowerCase().contains("production")) {
            productionMainPanel.playSound();
        }
        if (button.getText().toLowerCase().contains("research")) {
            pluginResearch.playSound();
        }

//        if (button.getText().toLowerCase().contains("megastructures")) {
//            pluginMega.playSound();
//        }
        if (button.getText().toLowerCase().contains("black site projects")) {
            specialProjectUIManager.playSound();
        }
    }

}
