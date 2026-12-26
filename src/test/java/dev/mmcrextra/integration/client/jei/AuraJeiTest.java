package dev.mmcrextra.integration.client.jei;

import dev.mmcrextra.integration.aura.AuraRequirement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static dev.mmcrextra.integration.aura.AuraRequirement.Pool.*;
import static org.junit.jupiter.api.Assertions.*;

class AuraJeiTest {
    @BeforeAll static void init() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static AuraRequirement cost(AuraRequirement.Pool pool, int n) {
        return new AuraRequirement(pool, n, List.of());
    }

    private void check(List<Component> lines, String name, String amount) {
        assertEquals(3, lines.size());
        assertEquals("block.mmcr_extra.mmcr_" + name + "_input",
                ((TranslatableContents) lines.get(0).getContents()).getKey());
        var cost = (TranslatableContents) lines.get(1).getContents();
        assertEquals("jei.mmcr_extra.aura.cost." + name,cost.getKey());
        assertEquals(amount,cost.getArgs()[0]);
        assertEquals("jei.mmcr_extra.aura.chunk",((TranslatableContents)lines.get(2).getContents()).getKey());
    }

    @Test void unrelatedRowsAndEmptyRequirementsStayNative() {
        assertNull(AuraJei.row(List.of()));
        var other = List.<Component>of(Component.literal("other"),Component.literal("one"), Component.literal("two"));
        assertSame(other,AuraJei.at(other,0));
    }
    @Test void singleCostAlwaysUsesTheLeftCell() {
        for (var pool : List.of(VIS,FLUX)) {
            var row = AuraJei.row(List.of(cost(pool,50)));
            assertNotNull(row);
            assertNull(row.icon());
            assertTrue(row.renderer() instanceof AuraJei.Bars);
            check(AuraJei.at(row.tooltip(),24), pool.id.getPath(), "50");
            assertTrue(AuraJei.at(row.tooltip(),74).isEmpty());
        }
    }
    @Test void separatedCellsAndGapsForEveryLayout() {
        var row = AuraJei.row(List.of(cost(FLUX,25), cost(VIS,60), cost(VIS,40)));
        assertNotNull(row);
        assertEquals(new AuraJei.Bars(100,25),row.renderer());
        for (int x=-1; x<152; x++) {
            var tip = AuraJei.at(row.tooltip(),x + 0.5);
            if (x >= 0 && x < 65) check(tip,"vis","100");
            else if (x >= 69 && x < 134) check(tip,"flux","25");
            else assertTrue(tip.isEmpty());
        }
    }
    @Test void overflowKeepsOtherConditionTipsAndTotalsAreWide() {
        var row = AuraJei.row(List.of(cost(VIS,Integer.MAX_VALUE),cost(VIS,Integer.MAX_VALUE),cost(FLUX,1)));
        assertNotNull(row);
        check(AuraJei.at(row.tooltip(),0),"vis","4294967294");
        var all = new ArrayList<>(row.tooltip());
        var other = Component.literal("second condition");
        all.add(other);
        assertEquals(List.of(other),AuraJei.at(all,66));
        assertEquals(4,AuraJei.at(all,0).size());
        assertEquals(other,AuraJei.at(all,79).getLast());
    }
}
