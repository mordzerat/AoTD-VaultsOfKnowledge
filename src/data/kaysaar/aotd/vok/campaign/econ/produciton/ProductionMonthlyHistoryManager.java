package data.kaysaar.aotd.vok.campaign.econ.produciton;

import com.fs.starfarer.api.Global;
import data.kaysaar.aotd.tot.produciton.specs.AoTDProductionSpecManager;
import data.kaysaar.aotd.tot.produciton.specs.AoTDProductionSpec;
import data.kaysaar.aotd.vok.campaign.econ.produciton.intel.AoTDProductionReportIntel;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

public class ProductionMonthlyHistoryManager {
    public class ProductionMonthlyData{
        public String idOfProduct;
        public AoTDProductionSpec.AoTDProductionSpecType productionType;
        public int currentAmount;
        public ProductionMonthlyData(String idOfProduct, AoTDProductionSpec.AoTDProductionSpecType productionType, int currentAmount){
            this.idOfProduct = idOfProduct;
            this.productionType = productionType;
            this.currentAmount = currentAmount;
        }
        public void addToAmount(int amount){
            currentAmount += amount;
        }

    }
    LinkedHashSet<ProductionMonthlyData> productionMonthlyDataFromPrevMonth = new LinkedHashSet<ProductionMonthlyData>();
    LinkedHashSet<ProductionMonthlyData> productionMonthlyDataFromCurrent= new LinkedHashSet<ProductionMonthlyData>();
    private transient ProductionReportOrder reportOrder;
    private transient List<ProductionReportOrder.Item> reportItems;
    private transient List<ReportLine> reportLines;

    public record ReportLine(AoTDProductionSpec spec, int amount, int cost, int icons) {}

    private static final String HISTORY_KEY = "$aotd_prod_his_manager";
    public static final int MAX_ICONS_PER_GROUP = 5;

    public static void prepareStoredReport() {
        var history = Global.getSector().getPersistentData().get(HISTORY_KEY);
        if (history instanceof ProductionMonthlyHistoryManager manager && manager.reportOrder == null) {
            manager.prepareReport();
        }
    }

    // Rebuild the transient plan after loading a save, or when deliveries are edited.
    private void prepareReport() {
        if (!hasPreviousDeliveries() || (reportOrder != null && matchesDeliveries())) return;
        if (reportOrder != null) reportOrder.cancel();
        reportLines = null;
        var items = new ArrayList<ProductionReportOrder.Item>();
        for (var row : productionMonthlyDataFromPrevMonth) {
            var spec = AoTDProductionSpecManager.getSpec(row.idOfProduct, row.productionType);
            int unitCost = spec != null && row.currentAmount > 0 ? spec.getProductionCost() : 0;
            items.add(new ProductionReportOrder.Item(row.idOfProduct, getProductionTypeOrder(row.productionType),
                    row.currentAmount, unitCost, spec != null));
        }
        reportItems = List.copyOf(items);
        reportOrder = new ProductionReportOrder(reportItems, Global.getSettings().getModManager().isModEnabled("xcore"));
    }

    private boolean matchesDeliveries() {
        if (reportItems == null || reportItems.size() != productionMonthlyDataFromPrevMonth.size()) return false;
        int i = 0;
        for (var row : productionMonthlyDataFromPrevMonth) {
            var item = reportItems.get(i++);
            if (item.type() != getProductionTypeOrder(row.productionType) || item.amount() != row.currentAmount
                    || !java.util.Objects.equals(item.id(), row.idOfProduct)) return false;
        }
        return true;
    }

    public int previousCost() {
        if (!hasPreviousDeliveries()) return 0;
        prepareReport();
        int total = 0;
        for (var item : reportItems) total += item.unitCost() * item.amount();
        return total;
    }

    public List<ReportLine> reportLines() {
        if (!hasPreviousDeliveries()) return List.of();
        prepareReport();
        if (reportLines == null) {
            var deliveries = previousDeliveries();
            var lines = new ArrayList<ReportLine>();
            for (var line : reportOrder.lines()) {
                var data = deliveries.get(line.index());
                var spec = AoTDProductionSpecManager.getSpec(data.idOfProduct, data.productionType);
                if (spec != null) lines.add(new ReportLine(spec, data.currentAmount, line.cost(), line.icons()));
            }
            reportLines = List.copyOf(lines);
        }
        return reportLines;
    }

    public LinkedHashSet<ProductionMonthlyData> getProductionMonthlyDataFromCurrent() {
        return getSortedProductionMonthlyData(productionMonthlyDataFromCurrent);
    }

    public LinkedHashSet<ProductionMonthlyData> getProductionMonthlyDataFromPrevMonth() {
        if (reportOrder == null) return getSortedProductionMonthlyData(productionMonthlyDataFromPrevMonth);
        List<ProductionMonthlyData> entries = previousDeliveries();
        List<Integer> types = entries.stream().map(row -> getProductionTypeOrder(row.productionType)).toList();
        LinkedHashSet<ProductionMonthlyData> result = new LinkedHashSet<>();
        for (int index : reportOrder.resolve(types)) result.add(entries.get(index));
        return result;
    }

    // Neither the cost total nor the Intel list needs a sorted collection.
    public List<ProductionMonthlyData> previousDeliveries() {
        return List.copyOf(productionMonthlyDataFromPrevMonth);
    }

    public boolean hasPreviousDeliveries() {
        return !productionMonthlyDataFromPrevMonth.isEmpty();
    }

    private LinkedHashSet<ProductionMonthlyData> getSortedProductionMonthlyData(
            LinkedHashSet<ProductionMonthlyData> data
    ) {
        List<ProductionMonthlyData> sorted = new ArrayList<>(data);

        sorted.sort(Comparator.comparingInt(o -> getProductionTypeOrder(o.productionType)));

        return new LinkedHashSet<>(sorted);
    }

    private int getProductionTypeOrder(AoTDProductionSpec.AoTDProductionSpecType type) {
        if (type == null) return 999;

        return switch (type) {
            case SHIP -> 0;
            case FIGHTER -> 1;
            case WEAPON -> 2;
            case SPECIAL_ITEM -> 3;
            case COMMODITY_ITEM -> 4;
        };
    }
    public static ProductionMonthlyHistoryManager getInstance(){
        if(!Global.getSector().getPersistentData().containsKey(HISTORY_KEY)){
            Global.getSector().getPersistentData().put(HISTORY_KEY, new ProductionMonthlyHistoryManager());
        }
        return (ProductionMonthlyHistoryManager) Global.getSector().getPersistentData().get(HISTORY_KEY);
    }
    public void addToCurrentProduction(String id, int amount , AoTDProductionSpec.AoTDProductionSpecType type){
        ProductionMonthlyData data = getDataForTypeCurrent(id,type);
        if(data==null){
            productionMonthlyDataFromCurrent.add(new ProductionMonthlyData(id,type,amount));
        }
        else{
            data.addToAmount(amount);
        }
    }
    public ProductionMonthlyData getDataForTypeCurrent(String id, AoTDProductionSpec.AoTDProductionSpecType type){
        for (ProductionMonthlyData productionMonthlyData : productionMonthlyDataFromCurrent) {
            if(productionMonthlyData.idOfProduct.equals(id)&&productionMonthlyData.productionType.equals(type)){
                return productionMonthlyData;
            }
        }
        return null;
    }
    public void executeMonthEnd(){
        if (reportOrder != null) reportOrder.cancel();
        reportOrder = null;
        reportLines = null;
        reportItems = null;
        productionMonthlyDataFromPrevMonth.clear();
        productionMonthlyDataFromPrevMonth.addAll(productionMonthlyDataFromCurrent);
        productionMonthlyDataFromCurrent.clear();
        if(!productionMonthlyDataFromPrevMonth.isEmpty()){
            prepareReport();
            AoTDProductionReportIntel intel = new AoTDProductionReportIntel();
            Global.getSector().getIntelManager().addIntel(intel);
        }

    }
}
