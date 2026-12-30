package data.kaysaar.aotd.vok.campaign.econ.produciton;

import java.util.ArrayList;
import java.util.List;

public final class ProductionReportOrderTest {
    public static void main(String[] args) {
        var types = new ArrayList<>(List.of(2, 1, 2, 0, 4, 3, 999));
        var snapshot = List.copyOf(types);
        var plan = new ProductionReportOrder(types);
        types.set(0, 0);
        assert plan.resolve(types).equals(List.of(0, 3, 1, 2, 5, 4, 6));
        assert plan.resolve(snapshot).equals(List.of(3, 1, 0, 2, 5, 4, 6));
        assert plan.resolve(snapshot) == plan.resolve(snapshot);
        plan.cancel();
    }
}
