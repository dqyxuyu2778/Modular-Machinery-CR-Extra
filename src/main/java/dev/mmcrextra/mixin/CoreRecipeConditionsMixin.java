package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.jei.JeiDisplayEntry;
import cn.howxu.mmcr.compat.jei.MachineRecipeCategory;
import dev.mmcrextra.integration.client.jei.*;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep native layout/slots, without treating non-consumable conditions as fluid quantities. */
@Mixin(value = MachineRecipeCategory.class, remap = false)
public abstract class CoreRecipeConditionsMixin {
    @Inject(method = "addGeneric", at = @At("HEAD"), cancellable = true)
    private static void eotp$conditionSlot(IRecipeSlotBuilder slot, JeiDisplayEntry entry, CallbackInfo ci) {
        if(entry.ingredient() instanceof ExtraJeiIngredient ingredient){ingredient.addTo(slot);ci.cancel();}
    }
}
