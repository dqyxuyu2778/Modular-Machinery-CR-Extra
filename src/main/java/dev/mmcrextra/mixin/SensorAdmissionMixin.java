package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.EffectiveRecipe;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.mmcrextra.api.factory.FactoryRules;
import dev.mmcrextra.api.processing.ParallelLimits;
import dev.mmcrextra.pattern.SensorAdmission;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import java.util.List;

@Mixin(value = MachineControllerBlockEntity.class, remap = false)
abstract class SensorAdmissionMixin {
    // 0.2.6 hasLane() probes without a material snapshot. The other path already plans inputs.
    @ModifyExpressionValue(require = 1, allow = 1, method = "probeHostedPattern(Lnet/minecraft/core/BlockPos;Ljava/util/List;Ljava/util/List;Ljava/util/Set;Lnet/minecraft/resources/ResourceLocation;Z)Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity$PatternProbe;", at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity;patternOutputsMatch(Ljava/util/List;Ljava/util/List;)Z"))
    private boolean extra$gateSensorLanes(boolean matched, @Local LocalRef<EffectiveRecipe> selected,
            @Local(argsOnly = true, ordinal = 1) List<?> inputs) {
        if (!matched) return false;
        var controller = (MachineControllerBlockEntity) (Object) this;
        var recipe = selected.get();
        if (!FactoryRules.acceptsPattern(controller, recipe.source())
                || inputs == null && !SensorAdmission.passes(controller, recipe)) return false;
        // Return the same cap to the grouping policy and to the input planner. The catalog
        // object itself stays untouched. The reservation must still pass live validation.
        long max = ParallelLimits.preview(controller, recipe);
        if (max <= 0) return false;
        if (max < recipe.parallelismLimit()) selected.set(new EffectiveRecipe(recipe.source(),
                recipe.requirements(), recipe.outputs(), recipe.duration(), max, recipe.factoryThreadLimit(),
                recipe.recipeThreadLimit(), recipe.parallelized(), recipe.structureVersion(),
                recipe.capabilityVersion(), recipe.modifierVersion(), recipe.stateVersion()));
        return true;
    }
}
