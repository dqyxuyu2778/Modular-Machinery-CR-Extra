package dev.mmcrextra.api.processing;

import cn.howxu.mmcr.api.machine.definition.RecipeStartContext.ExecutionSnapshot;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier.IOType;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandlerRegistry;
import cn.howxu.mmcr.api.recipe.requirement.RequirementType;
import dev.mmcrextra.integration.CoreRequirement;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SpellQuoteTest {
    @Test void oneCastPerOutputBeforeInputPaymentAndAtExactPatternReservation() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var id = ResourceLocation.parse("mmcr_extra:spell");
        var fixture = new RequirementType.Definition<>(id, CoreRequirement.CODEC, new CoreRequirement.Handler());
        try (var registry = RequirementHandlerRegistry.openTestScope()) {
            var previous = CoreRequirement.TYPES.put(id, fixture);
            try {
                RequirementHandlerRegistry.register(fixture);
                checkQuote();
            } finally {
                if (previous == null) CoreRequirement.TYPES.remove(id);
                else CoreRequirement.TYPES.put(id, previous);
            }
        }
    }

    private void checkQuote() {
        var inputsOnly = new ExecutionSnapshot(20, List.of(), List.of());
        assertEquals(64, ParallelLimits.quote(null, null, inputsOnly, 64));
        for (boolean continuous : new boolean[]{false,true}) {
            var spell = new CoreRequirement(ResourceLocation.parse("mmcr_extra:spell"), IOType.OUTPUT,
                    ResourceLocation.parse("test:cast"), 1, 0, Double.MAX_VALUE, 1, continuous, List.of());
            var active = new ExecutionSnapshot(20, List.of(spell), List.of());
            assertEquals(1, ParallelLimits.quote(null, null, active, 64));
            assertEquals(0, ParallelLimits.quote(null, null, active, 0));
            assertTrue(ParallelLimits.fits(null, null, active, 1, 64));
            assertFalse(ParallelLimits.fits(null, null, active, 2, 64));
        }
    }
}
