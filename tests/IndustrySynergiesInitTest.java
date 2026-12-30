package data.kaysaar.aotd.vok.campaign.econ.conditions;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorAPI;
import com.fs.starfarer.api.campaign.CampaignClockAPI;
import java.lang.reflect.Proxy;

/** ScriptStore instantiates conditions before the campaign engine is available. */
public final class IndustrySynergiesInitTest {
    public static void main(String[] args) {
        assert Global.getSector() == null;
        var condition = new IndustrySynergiesCond();
        condition.advance(0f);
        assert condition.util == null;
        var loader = IndustrySynergiesInitTest.class.getClassLoader();
        Object clock = Proxy.newProxyInstance(loader, new Class[]{CampaignClockAPI.class}, (o, method, values) -> {
            if (method.getName().equals("getSecondsPerDay")) return 10f;
            throw new AssertionError(method);
        });
        Global.setSector((SectorAPI) Proxy.newProxyInstance(loader, new Class[]{SectorAPI.class}, (o, method, values) -> {
            if (method.getName().equals("getClock")) return clock;
            throw new AssertionError(method);
        }));
        condition.advance(0.1f);
        var interval = condition.util;
        assert interval != null;
        condition.advance(0.1f);
        assert interval == condition.util;
        System.out.println("PASS condition construction before campaign and clock initialization");
    }
}
