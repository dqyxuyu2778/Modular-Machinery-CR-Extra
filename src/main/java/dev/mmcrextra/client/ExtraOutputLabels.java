package dev.mmcrextra.client;

import dev.mmcrextra.integration.CoreOutput;
import dev.mmcrextra.integration.meteor.MeteorOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import cn.howxu.mmcr.client.gui.OutputFormats;
import cn.howxu.mmcr.util.ReadableNumber;
import net.minecraft.network.chat.Component;
import java.util.List;

/** Fallback for pre-OutputKind, typed MachineOutput values. MMCR formatters always win. */
public final class ExtraOutputLabels {
    private ExtraOutputLabels() {}

    public static OutputFormats.Line fallback(OutputFormats.Line original, MachineOutput output, long amount) {
        if (original != null || amount <= 0) return original;
        Component name;
        ItemStack icon = ItemStack.EMPTY;
        if (output instanceof CoreOutput extra) {
            var requirement = extra.requirement();
            var key = requirement.key();
            name = switch (requirement.kind().getPath()) {
                case "essentia" -> Component.translatableWithFallback(key.toLanguageKey("aspect"), key.getPath());
                case "spell" -> Component.translatableWithFallback(key.toLanguageKey("spell"), key.getPath())
                        .append(" " + requirement.spellLevel());
                default -> null;
            };
            if (name == null) return null;
        } else if (output instanceof MeteorOutput meteor) {
            var catalyst = BuiltInRegistries.ITEM.getOptional(meteor.catalyst()).orElse(null);
            if (catalyst == null) return null;
            icon = new ItemStack(catalyst);
            name = Component.translatable("jei.mmcr_extra.meteor", catalyst.getDescription());
        } else {
            return null;
        }
        var line = amount == 1 ? name : name.copy().append(" × ").append(ReadableNumber.formatExact(amount));
        return new OutputFormats.Line(line, List.of(line), icon);
    }
}
