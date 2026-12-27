package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.machine.FactoryThreadSpec;
import cn.howxu.mmcr.api.machine.Machine;
import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.recipe.FactoryRecipeThread;
import cn.howxu.mmcr.internal.runtime.FactoryRuntime;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.mmcrextra.api.factory.FactoryRules;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FactoryRuntime.class, remap = false)
abstract class FactoryRuntimeMixin {
    @Shadow private Machine syncedCoreMachine;

    // 0.2.6 trims physical lanes on shrink but hostedLanesCurrent checks only machine, pool and catalog.
    // Only real limit changes on registered, named factories need a native reconciliation.
    @Inject(method = "setLaneLimit(I)Z", at = @At("TAIL"), require = 1, allow = 1)
    private void mmcrExtra$resize(int requested, CallbackInfoReturnable<Boolean> changed) {
        Machine machine = syncedCoreMachine;
        if (changed.getReturnValueZ() && machine != null && FactoryRules.registered(machine.registryName())
                && !FactoryRules.threads(machine.registryName(), machine.factoryThreads()).isEmpty()) {
            syncedCoreMachine = null;
        }
    }

    // MachineStructureRegistry.toRuntimeMachine creates an empty list for MachineRegistration.
    // Both entry points must see identical names and ordering, including load before first tick.
    @WrapOperation(method = {
            "syncCoreLanes(Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity;Lcn/howxu/mmcr/api/machine/Machine;Ljava/util/List;)Z",
            "load(Lnet/minecraft/nbt/CompoundTag;Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity;Lnet/minecraft/core/HolderLookup$Provider;)V"
    }, at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/api/machine/Machine;factoryThreads()Ljava/util/List;"),
            require = 2, allow = 2)
    private List<FactoryThreadSpec> mmcrExtra$threads(Machine machine, Operation<List<FactoryThreadSpec>> original) {
        return FactoryRules.threads(machine.registryName(), original.call(machine));
    }

    // MMCR checks its lane count, reservations, pending work and active recipe counts first.
    // A false patternOwner is also used during pattern probes.
    @ModifyReturnValue(method = "startEligible(Lcn/howxu/mmcr/internal/recipe/FactoryRecipeThread;Lcn/howxu/mmcr/api/recipe/MachineRecipe;Z)Z",
            at = @At("RETURN"), require = 1)
    private boolean mmcrExtra$admit(boolean eligible, FactoryRecipeThread lane, MachineRecipe recipe, boolean patternOwner) {
        return eligible && FactoryRules.permits(lane, recipe, patternOwner);
    }

    // All four pattern preparation paths converge here. MMCR releases a prepared reservation
    // in its finally block if the second eligibility check fails.
    @ModifyExpressionValue(method = "reservePatternStart(Lcn/howxu/mmcr/internal/recipe/FactoryRecipeThread;Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLjava/util/List;Lnet/minecraft/core/BlockPos;Ljava/util/function/LongFunction;ZZ)Lcn/howxu/mmcr/internal/runtime/FactoryRuntime$PatternLane;",
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/recipe/FactoryRecipeThread;canStartPatternRecipe(Lcn/howxu/mmcr/api/recipe/MachineRecipe;)Z"),
            require = 2, allow = 2)
    private boolean mmcrExtra$pattern(boolean nativeResult, @Local(argsOnly = true) FactoryRecipeThread lane,
                                     @Local(argsOnly = true) MachineRecipe recipe) {
        if (!nativeResult || !FactoryRules.permitsSource(lane, recipe, true)) return false;
        // MMCR's ordinary pattern path can prepare a fresh dynamic lane before addLane binds
        // its eligibility predicate. Installed lanes already ran the shared condition.
        return ((FactoryRuntime) (Object) this).contains(lane.runtime()) || FactoryRules.permits(lane, recipe, false);
    }
}
