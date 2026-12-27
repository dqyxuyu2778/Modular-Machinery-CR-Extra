package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.recipe.FactoryRecipeThread;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.mmcrextra.api.factory.FactoryRules;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FactoryRecipeThread.class, remap = false)
abstract class FactoryCandidatesMixin {
    // Both overloads pass through the long form. Keep MMCR's catalog and player filters intact.
    @ModifyReturnValue(method = "candidatesFor(Ljava/util/List;J)Ljava/util/List;", at = @At("RETURN"), require = 1)
    private List<MachineRecipe> mmcrExtra$candidates(List<MachineRecipe> source) {
        if (source.isEmpty()) return source;
        var lane = (FactoryRecipeThread) (Object) this;
        return FactoryRules.filter(lane.runtime().controller(), lane, source);
    }
}
