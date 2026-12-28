package dev.mmcrextra.mixin.cei;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import dev.mmcrextra.integration.cei.InfusionEnvironment;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfuserBlockEntity;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfusingRecipe;

@Mixin(value = InfusingRecipe.class, remap = false)
abstract class InfusingRecipeMixin {
    // Both CEI recipes and adapted Apothic recipes pass this boundary before any extraction.
    @Inject(method = "process(Lplus/dragons/createenchantmentindustry/integration/apothic_enchanting/common/processing/infuser/InfuserBlockEntity;Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private static void mmcrExtra$validatePayment(InfuserBlockEntity infuser, BasinBlockEntity basin,
                                                Recipe<?> recipe, boolean simulate, CallbackInfoReturnable<Boolean> cir) {
        if (!simulate && !InfusionEnvironment.mayCommit(infuser, recipe)) cir.setReturnValue(false);
    }

    // Only an otherwise eligible candidate needs an extension check. Returning false lets CEI
    // try every later holder and also blocks its continueWithPreviousRecipe fast path.
    @ModifyReturnValue(method = "process(Lplus/dragons/createenchantmentindustry/integration/apothic_enchanting/common/processing/infuser/InfuserBlockEntity;Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
            at = @At("RETURN"))
    private static boolean mmcrExtra$admitMatch(boolean nativeResult, InfuserBlockEntity infuser,
                                               BasinBlockEntity basin, Recipe<?> recipe, boolean simulate) {
        return nativeResult && (!simulate || InfusionEnvironment.mayStart(infuser, recipe));
    }
}
