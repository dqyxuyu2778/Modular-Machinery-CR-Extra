package dev.mmcrextra.integration.client.jei;

import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import cn.howxu.mmcr.compat.jei.MachineRecipeLayout;
import dev.mmcrextra.Integrations;
import dev.mmcrextra.integration.goety.SoulEnergyRequirement;
import dev.mmcrextra.integration.meteor.MeteorOutput;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

public final class SoulMeteorJei {
    public static List<Component> lines(MachineRecipeDisplay recipe) {
        var lines = new ArrayList<Component>();
        collect(recipe, lines);
        return lines;
    }

    public static int height(MachineRecipeDisplay recipe) {
        return collect(recipe, null) * 10;
    }

    // Measuring the layout does not need translated components, item lookups or a temporary list.
    private static int collect(MachineRecipeDisplay recipe, List<Component> lines) {
        int count = 0;
        if (Integrations.has("goety")) {
            long amount = 0;
            for (var requirement : recipe.recipe().requirements()) {
                if (requirement instanceof SoulEnergyRequirement soul) amount += soul.amount();
            }
            if (amount > 0) {
                count++;
                if (lines != null) lines.add(Component.translatable("jei.mmcr_extra.soul_energy", amount));
            }
        }
        if (Integrations.has("neovitae")) {
            for (var output : recipe.recipe().machineOutputs()) {
                if (output instanceof MeteorOutput meteor) {
                    count++;
                    if (lines != null) lines.add(Component.translatable("jei.mmcr_extra.meteor",
                            BuiltInRegistries.ITEM.get(meteor.catalyst()).getDescription()));
                }
            }
        }
        return count;
    }

    public static void draw(MachineRecipeDisplay recipe, MachineRecipeLayout layout, GuiGraphics graphics) {
        var lines = lines(recipe);
        int top = layout.informationTextY(recipe) - lines.size() * 10
                - (ExtraRecipeMetadata.apotheosis(recipe) ? ApotheosisJei.height(recipe) : 0)
                - ExtraRecipeMetadata.radiationHeight(recipe) - ExtraRecipeMetadata.emberHeight(recipe);
        for (int i = 0; i < lines.size(); i++) {
            graphics.pose().pushPose();
            try {
                graphics.pose().translate(4, top + i * 10 + 1, 0);
                graphics.pose().scale(.75f, .75f, 1);
                graphics.drawString(Minecraft.getInstance().font, lines.get(i), 0, 0, 0x404040, false);
            } finally {
                graphics.pose().popPose();
            }
        }
    }
}
