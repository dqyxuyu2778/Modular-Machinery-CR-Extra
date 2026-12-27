package dev.mmcrextra.pattern;

import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier.IOType;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.api.recipe.requirement.RequirementType;
import dev.mmcrextra.integration.CoreRequirement;
import dev.mmcrextra.integration.anvil.GridRequirement;
import dev.mmcrextra.integration.apotheosis.ApotheosisRequirement;
import dev.mmcrextra.integration.apotheosis.ApotheosisStat;
import dev.mmcrextra.integration.aura.AuraRequirement;
import dev.mmcrextra.integration.dragon.DragonBreathRequirement;
import dev.mmcrextra.integration.optical.OpticalRequirement;
import dev.mmcrextra.integration.world.WorldConditionRequirement;
import dev.mmcrextra.integration.world.WorldSensorKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SensorAdmissionTest {
    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static CoreRequirement core(String name) {
        return new CoreRequirement(ResourceLocation.parse("mmcr_extra:" + name),
                name.equals("spell") ? IOType.OUTPUT : IOType.INPUT, ResourceLocation.parse("test:resource"),
                1, 0, 10, 1, false, List.of());
    }

    @Test void ordinaryInputsCastsAndUnrelatedIdsAreExcludedWithoutResolvingHandlers() {
        MachineRequirement unrelated = new MachineRequirement() {
            @Override public RequirementType<?> type() { throw new AssertionError("Unrelated handler touched"); }
            @Override public IOType io() { return IOType.INPUT; }
        };
        assertTrue(SensorAdmission.conditions(List.of(unrelated, core("essentia"), core("lumen"), core("spell"),
                core("element"), core("ember"), core("soul_energy"))).isEmpty());
        assertFalse(SensorAdmission.canBuffer(List.of(), List.of()));
    }

    @Test void allExistingGatesAreOptedInAndReservationsRetainDuplicatesAndOrder() {
        var vis = new AuraRequirement(AuraRequirement.Pool.VIS, 3, List.of());
        var expected = List.<MachineRequirement>of(vis, new AuraRequirement(AuraRequirement.Pool.FLUX, 4, List.of()),
                new GridRequirement(200, List.of()),
                new OpticalRequirement("any", 0, "any", -1, "any", List.of("test:attribute"), List.of()),
                new DragonBreathRequirement("fire", List.of()), core("biome"), core("radiation"),
                new ApotheosisRequirement(ApotheosisStat.ARCANA, 0.5, 4.0, List.of()),
                new WorldConditionRequirement(WorldSensorKind.WEATHER, List.of("rain", "thunder"), 0, 23999, List.of()),
                new WorldConditionRequirement(WorldSensorKind.MOON_PHASE, List.of("1", "4"), 0, 23999, List.of()),
                new WorldConditionRequirement(WorldSensorKind.TIME, List.of(), 18000, 4000, List.of()),
                new WorldConditionRequirement(WorldSensorKind.DIMENSION, List.of("test:first", "test:second"), 0, 23999, List.of()),
                vis);
        var mixed = new ArrayList<>(expected);
        mixed.addFirst(core("lumen"));
        mixed.add(5, core("spell"));
        mixed.add(core("essentia"));
        assertEquals(expected, SensorAdmission.conditions(mixed));
        for (var gate : expected) assertEquals(List.of(gate), SensorAdmission.conditions(List.of(gate)));
    }
}
