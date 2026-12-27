package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import dev.mmcrextra.api.client.jei.RecipePages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Project before MMCR resolves ingredients. The server's registered recipe stays untouched. */
@Mixin(value = MachineRecipeDisplay.class, remap = false)
abstract class RecipeDisplayProjectionMixin {
    @ModifyVariable(method = "from(Lcn/howxu/mmcr/api/recipe/MachineRecipe;Lnet/minecraft/core/RegistryAccess;)Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;",
            at = @At("HEAD"), argsOnly = true, index = 0, require = 1, allow = 1)
    private static MachineRecipe extra$project(MachineRecipe original) {
        return RecipePages.project(original);
    }
}
