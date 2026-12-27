package dev.mmcrextra.mixin;

import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.mmcrextra.factory.IntegratedControllers;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Let MMCR coalesce completions and run a fresh discovery instead of immediately
 * restarting the remembered recipe, which could monopolise a full shared budget.
 */
@Mixin(targets = "cn.howxu.mmcr.internal.runtime.ControllerRecipeRuntime$Process", remap = false)
abstract class SharedFactoryRestartMixin {
    @WrapOperation(method = "ended(Z)V", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity;recipeExecutionEligible(Lnet/minecraft/server/level/ServerLevel;)Z"))
    private boolean mmcrExtra$allowDirectRestart(MachineControllerBlockEntity controller, ServerLevel level,
                                                 Operation<Boolean> eligible) {
        return !IntegratedControllers.shares(controller) && eligible.call(controller, level);
    }
}
