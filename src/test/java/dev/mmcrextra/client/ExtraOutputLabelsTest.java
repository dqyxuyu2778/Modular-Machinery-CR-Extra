package dev.mmcrextra.client;

import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.client.gui.OutputFormats;
import cn.howxu.mmcr.util.ReadableNumber;
import dev.mmcrextra.integration.CoreOutput;
import dev.mmcrextra.integration.CoreRequirement;
import dev.mmcrextra.integration.meteor.MeteorOutput;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExtraOutputLabelsTest {
    @BeforeAll static void init() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static CoreOutput output(String family, int level) {
        return new CoreOutput(new CoreRequirement(ResourceLocation.parse("mmcr_extra:" + family),
                RecipeModifier.IOType.OUTPUT, ResourceLocation.parse("testing:crystal"), 17, 0,
                Double.MAX_VALUE, level, false, List.of("output")), 1f);
    }

    @Test void firstFormatterWinsEvenForRecognizedOutputs() {
        var line = new OutputFormats.Line(Component.literal("upstream"), List.of(), ItemStack.EMPTY);
        assertSame(line, ExtraOutputLabels.fallback(line, output("essentia", 1), 17));
        assertSame(line, ExtraOutputLabels.fallback(line, output("spell", 2), 0));
        assertNull(ExtraOutputLabels.fallback(null, output("spell", 2), 0));
        assertNull(ExtraOutputLabels.fallback(null, output("essentia", 1), -1));
    }

    @Test void preserveTranslationLevelAndActualBatchCount() {
        var essence = ExtraOutputLabels.fallback(null, output("essentia", 1), 1);
        assertEquals("aspect.testing.crystal", ((TranslatableContents) essence.text().getContents()).getKey());
        assertEquals("crystal", essence.text().getString());
        assertTrue(essence.icon().isEmpty());
        var spell = ExtraOutputLabels.fallback(null, output("spell", 7), 2718);
        assertEquals("spell.testing.crystal", ((TranslatableContents) spell.text().getContents()).getKey());
        assertEquals("crystal 7 × " + ReadableNumber.formatExact(2718), spell.text().getString());
        assertEquals(List.of(spell.text()), spell.tooltip());
    }

    @Test void meteorUsesRealCatalystAndDefensiveIconCopies() {
        var meteor = new MeteorOutput(ResourceLocation.parse("minecraft:iron_ingot"), 1f, List.of());
        var line = ExtraOutputLabels.fallback(null, meteor, 2);
        assertEquals("jei.mmcr_extra.meteor", ((TranslatableContents) line.text().getContents()).getKey());
        assertTrue(line.icon().is(Items.IRON_INGOT));
        line.icon().setCount(0);
        assertEquals(1, line.icon().getCount());
        assertNull(ExtraOutputLabels.fallback(null,
                new MeteorOutput(ResourceLocation.parse("testing:no_such_catalyst"), 1f, List.of()), 1));
    }
}
