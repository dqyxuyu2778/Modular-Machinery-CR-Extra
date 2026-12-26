package dev.mmcrextra.mixin;

import dev.mmcrextra.integration.CoreOutput;
import dev.mmcrextra.integration.meteor.MeteorOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import cn.howxu.mmcr.client.gui.OutputFormats;
import cn.howxu.mmcr.util.ReadableNumber;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Preserve any MMCR formatter. Typed legacy outputs have no public OutputKind handle. */
@Mixin(value = OutputFormats.class, remap = false)
public abstract class ExtraOutputLabelMixin {
    @Inject(method = "line", at = @At("RETURN"), cancellable = true)
    private static void extra$describe(MachineOutput output, long amount, CallbackInfoReturnable<OutputFormats.Line> result) {
        if (result.getReturnValue() != null || amount <= 0) return;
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
            if (name == null) return;
        } else if (output instanceof MeteorOutput meteor) {
            var catalyst = BuiltInRegistries.ITEM.getOptional(meteor.catalyst()).orElse(null);
            if (catalyst == null) return;
            icon = new ItemStack(catalyst);
            name = Component.translatable("jei.mmcr_extra.meteor", catalyst.getDescription());
        } else {
            return;
        }
        var line = amount == 1 ? name : name.copy().append(" × ").append(ReadableNumber.formatExact(amount));
        result.setReturnValue(new OutputFormats.Line(line, List.of(line), icon));
    }
}
