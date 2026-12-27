package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.recipe.FactoryRecipeThread;
import cn.howxu.mmcr.internal.recipe.RecipeThread;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.mmcrextra.api.factory.FactoryRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RecipeThread.class, remap = false)
abstract class FactoryAutomaticMixin {
    // Ordinary discovery and direct restarts both call submit. current() guards delayed payment.
    // Keep machine recipe threads and pattern preparation untouched.
    @WrapOperation(method = {
            "submit(Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLcn/howxu/mmcr/api/recipe/InputScope;Ljava/util/function/Consumer;)V",
            "current(Lcn/howxu/mmcr/internal/recipe/RecipeThread$Start;)Z"
    }, at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/recipe/RecipeThread;isStartCandidateEligible(Lcn/howxu/mmcr/api/recipe/MachineRecipe;)Z"),
            require = 2, allow = 2)
    private boolean mmcrExtra$automatic(RecipeThread thread, MachineRecipe recipe, Operation<Boolean> original) {
        return original.call(thread, recipe) && (!(thread instanceof FactoryRecipeThread lane)
                || FactoryRules.permitsSource(lane, recipe, false));
    }
}
