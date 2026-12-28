package dev.mmcrextra.integration.client.jei;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import dev.mmcrextra.integration.CoreRequirement;
import dev.mmcrextra.integration.world.WorldConditionRequirement;
import dev.mmcrextra.integration.world.WorldSensorKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MetadataRowsTest {
    @BeforeAll static void init() throws ReflectiveOperationException {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        var mods = ModList.get() == null ? ModList.of(List.of(), List.of()) : ModList.get();
        // Plain JUnit does not run FML's package-private mod-index phase. Fill only a fresh empty fixture.
        if (mods.getSortedMods() == null && mods.getMods().isEmpty()) {
            var initialize = ModList.class.getDeclaredMethod("setLoadedMods", List.class);
            initialize.setAccessible(true);
            initialize.invoke(mods, List.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        WorldConditionRequirement.register();
        CoreRequirement.register();
    }

    private static MachineRecipeDisplay display(List<MachineRequirement> needs) {
        var pool = ResourceLocation.parse("testing:metadata");
        var id = pool.withSuffix("/sensors");
        var recipe = new MachineRecipe(id, pool, 40, needs, List.of(), List.of(), 0, 1,
                false, false, false, Set.of());
        // No JEI runtime or ingredient adapter discovery is needed for measuring detail rows.
        return new MachineRecipeDisplay(recipe, id, pool, 40, List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), Set.of());
    }

    private static void check(MachineRecipeDisplay display, List<String> groups, List<Integer> rows) {
        assertEquals(groups, SensorConditionsJei.groups(display));
        assertEquals(!groups.isEmpty(), SensorConditionsJei.applies(display));
        assertEquals(rows.size() * 10, SensorConditionsJei.height(display));
        var actual = new ArrayList<Integer>();
        ExtraRecipeMetadata.rows(display, actual);
        assertEquals(rows, actual);
        assertEquals(rows.stream().mapToInt(Integer::intValue).sum(), ExtraRecipeMetadata.height(display));
        assertEquals(!rows.isEmpty(), ExtraRecipeMetadata.applies(display));
        assertEquals(SoulMeteorJei.lines(display).size() * 10, SoulMeteorJei.height(display));
    }

    @Test void ordinaryRecipeHasNoMetadataOrRows() {
        check(display(List.of()), List.of(), List.of());
    }

    @Test void uniqueSensorFamiliesRetainOrderAndWrapAfterFour() {
        var weather = new WorldConditionRequirement(WorldSensorKind.WEATHER, List.of("rain"), 0, 23999, List.of());
        var moon = new WorldConditionRequirement(WorldSensorKind.MOON_PHASE, List.of("2"), 0, 23999, List.of());
        var dimension = new WorldConditionRequirement(WorldSensorKind.DIMENSION,
                List.of("minecraft:overworld"), 0, 23999, List.of());
        var time = new WorldConditionRequirement(WorldSensorKind.TIME, List.of(), 500, 4000, List.of());
        var biome = new CoreRequirement(ResourceLocation.parse("mmcr_extra:biome"), RecipeModifier.IOType.INPUT,
                ResourceLocation.parse("minecraft:plains"), 1, 0, Double.MAX_VALUE, 1, false, List.of());
        check(display(List.of(time, moon, weather, dimension, weather)),
                List.of("weather", "dimension", "moon_phase", "time"), List.of(10));
        check(display(List.of(time, moon, weather, dimension, weather, biome)),
                List.of("biome", "weather", "dimension", "moon_phase", "time"), List.of(10, 10));
    }

    @org.junit.jupiter.api.Test void industrialCanvasFitsWhileKeepingNativeRowsAndTransferOffset() {
        org.junit.jupiter.api.Assertions.assertEquals(176, ExtraRecipeMetadata.industrialHeight(220, 300));
        org.junit.jupiter.api.Assertions.assertEquals(280, ExtraRecipeMetadata.industrialHeight(280, 450));
        for (int h = 240; h <= 720; h++) {
            int canvas = ExtraRecipeMetadata.industrialHeight(220, h);
            org.junit.jupiter.api.Assertions.assertTrue(canvas + 124 <= h);
            org.junit.jupiter.api.Assertions.assertEquals(71, ExtraRecipeMetadata.industrialHeight(71, h));
            org.junit.jupiter.api.Assertions.assertEquals(110, ExtraRecipeMetadata.industrialHeight(110, h));
        }
    }
}
