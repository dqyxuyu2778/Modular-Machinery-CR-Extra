package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.MachineOutput;
import cn.howxu.mmcr.client.gui.OutputFormats;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.mmcrextra.client.ExtraOutputLabels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = OutputFormats.class, remap = false)
public abstract class ExtraOutputLabelMixin {
    @ModifyReturnValue(method = "line", at = @At("RETURN"), require = 1, allow = 1)
    private static OutputFormats.Line extra$describe(OutputFormats.Line original, MachineOutput output, long amount) {
        return ExtraOutputLabels.fallback(original, output, amount);
    }
}
