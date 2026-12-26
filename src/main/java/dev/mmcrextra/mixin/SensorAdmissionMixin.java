package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.EffectiveRecipe;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.mmcrextra.pattern.SensorAdmission;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import java.util.List;

@Mixin(value = MachineControllerBlockEntity.class, remap = false)
abstract class SensorAdmissionMixin {
    // 0.2.6 hasLane() probes without a material snapshot. The other path already plans inputs.
    @WrapOperation(method = "probeHostedPattern(Lnet/minecraft/core/BlockPos;Ljava/util/List;Ljava/util/List;Ljava/util/Set;Lnet/minecraft/resources/ResourceLocation;Z)Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity$PatternProbe;", at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity;patternOutputsMatch(Ljava/util/List;Ljava/util/List;)Z"))
    private boolean extra$gateSensorLanes(List<MachineOutput> outputs, List<MachineOutput> hints,
            Operation<Boolean> original, @Local EffectiveRecipe recipe, @Local(argsOnly = true, ordinal = 1) List<?> inputs) {
        return original.call(outputs, hints) && (inputs != null ||
                SensorAdmission.passes((MachineControllerBlockEntity) (Object) this, recipe));
    }
}
