package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.block.MachineControllerBlock;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.runtime.FactoryRuntime;
import cn.howxu.mmcr.internal.runtime.PatternStartReservation;
import cn.howxu.mmcr.internal.runtime.ResourceAvailabilityNotifier.Reason;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import cn.howxu.mmcr.internal.tile.MachineControllerRuntime;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.mmcrextra.api.factory.FactoryControl;
import dev.mmcrextra.api.factory.FactoryRules;
import dev.mmcrextra.factory.IntegratedControllers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MachineControllerBlockEntity.class, remap = false)
abstract class IntegratedControllerMixin implements FactoryControl {
    @Shadow @Final private MachineControllerRuntime runtime;
    @Shadow private CompoundTag pendingFactoryRuntimeInput;
    @Shadow private boolean restoringFactoryRuntime;
    @Shadow private void discardWorkForRecipePoolChange() { throw new AssertionError(); }
    @Shadow private void broadcastStateIfChanged() { throw new AssertionError(); }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void mmcrExtra$bind(BlockPos pos, BlockState state, CallbackInfo ci) {
        var controller = (MachineControllerBlockEntity) (Object) this;
        if (state.getBlock() instanceof MachineControllerBlock block) {
            var target = (IntegratedControllers.Binding) (Object) controller.componentRuntime();
            target.mmcrExtra$bindFactory(IntegratedControllers.mode(block.machineId()), controller);
        }
    }

    // Apply every ceiling to the actual native result. Never force a lane onto a smaller controller.
    @ModifyReturnValue(method = "effectiveFactoryThreadLimit()I", at = @At("RETURN"), require = 1)
    private int mmcrExtra$capLanes(int original) {
        var self = (MachineControllerBlockEntity) (Object) this;
        int cap = FactoryRules.limit(FactoryRules.machineId(self), original);
        var mode = ((IntegratedControllers.Binding) (Object) self.componentRuntime()).mmcrExtra$factoryMode();
        if (mode == IntegratedControllers.Mode.EXTERNAL) return cap;
        var structure = self.currentStructureSnapshot();
        var machine = structure.machine() == null ? structure.configuredMachine() : structure.machine();
        return machine == null ? cap : Math.min(cap, Math.max(1, machine.factoryThreadLimit()));
    }

    @ModifyExpressionValue(method = "refreshDirectSignal()V", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/tile/DirectSignalWatch;powered(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean mmcrExtra$paused(boolean powered) {
        return powered || FactoryRules.paused((MachineControllerBlockEntity) (Object) this);
    }

    // notifyProcesses still receives the unmodified output notification. Only idle discovery is woken.
    @ModifyArg(method = "notifyResourceAvailability(Lcn/howxu/mmcr/internal/runtime/ResourceAvailabilityNotifier$Reason;Ljava/lang/Object;Lnet/minecraft/core/BlockPos;)V",
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/runtime/ControllerRecipeRuntime;changed(Lcn/howxu/mmcr/internal/runtime/ResourceAvailabilityNotifier$Reason;)V"),
            index = 0, require = 1, allow = 1)
    private Reason mmcrExtra$space(Reason reason) {
        return reason == Reason.OUTPUT_CAPACITY && FactoryRules.wakeOnOutput((MachineControllerBlockEntity) (Object) this)
                && !mmcrExtra$hasActiveLane() ? Reason.INPUT_AVAILABLE : reason;
    }

    // MMCR already guards hosted/exact starts. Its three other ingress paths return
    // an unguarded proposal. Reuse its own lane check at commit, including live policy.
    // Slice after laneId() so the unrelated single-machine branch is never intercepted.
    @ModifyExpressionValue(method = {
            "reservePatternStart(Lnet/minecraft/core/BlockPos;Ljava/util/List;Ljava/util/List;)Lcn/howxu/mmcr/internal/runtime/PatternStartReservation;",
            "reservePendingPatternStart(Lnet/minecraft/core/BlockPos;Ljava/util/List;JLjava/util/function/LongFunction;Ljava/util/function/BooleanSupplier;Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity$PendingPatternCursor;)Lcn/howxu/mmcr/internal/runtime/PatternStartReservation;",
            "reservePatternStarts(Lnet/minecraft/core/BlockPos;Ljava/util/List;JLjava/util/function/LongFunction;)Lcn/howxu/mmcr/internal/runtime/PatternStartBatchReservation;"
    }, slice = @Slice(from = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/runtime/FactoryRuntime$PatternLane;laneId()Ljava/lang/String;")),
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/runtime/PatternStartReservation;reserved(Lcn/howxu/mmcr/api/recipe/MachineRecipe;Ljava/lang/String;Lcn/howxu/mmcr/internal/runtime/CraftingRuntime;Lcn/howxu/mmcr/internal/runtime/CraftingRuntime$PreparedStart;Ljava/lang/Runnable;)Lcn/howxu/mmcr/internal/runtime/PatternStartReservation;"),
            require = 3, allow = 3)
    private PatternStartReservation mmcrExtra$guard(PatternStartReservation proposal,
            @Local FactoryRuntime factory, @Local FactoryRuntime.PatternLane lane) {
        if (!FactoryRules.registered(FactoryRules.machineId((MachineControllerBlockEntity)(Object)this))) return proposal;
        return proposal.guard(() -> factory.patternStartCurrent(lane));
    }

    @Override public void mmcrExtra$settingsChanged(boolean discardWork, boolean refreshSignal) {
        var owner = (MachineControllerBlockEntity) (Object) this;
        if (!FactoryRules.registered(FactoryRules.machineId(owner))) return;
        if (discardWork) discardWorkForRecipePoolChange();
        if (refreshSignal) owner.refreshDirectSignal();
        owner.setChanged();
        owner.notifyResourceAvailability(Reason.INPUT_AVAILABLE, null);
        broadcastStateIfChanged();
    }

    @Override public boolean mmcrExtra$restoring() {
        return pendingFactoryRuntimeInput != null || restoringFactoryRuntime;
    }

    @Override public boolean mmcrExtra$hasActiveLane() {
        return runtime.factoryRuntime().activeLaneCount() != 0;
    }

    @Override public boolean mmcrExtra$checkFixedLanes(MachineRecipe recipe) {
        var owner = (MachineControllerBlockEntity) (Object) this;
        var factory = runtime.factoryRuntime();
        int installed = factory.laneCount();
        // Both upstream probes already checked the installed lanes when the factory is full.
        // A vacant *position* is not a usable thread if the pool disallows dynamic lanes.
        return installed >= owner.effectiveFactoryThreadLimit()
                || factory.supportsPatternRecipe(owner, recipe, installed);
    }

    @Override public CraftingRuntime mmcrExtra$firstActiveLane() {
        var active = runtime.factoryRuntime().activeRuntimes();
        return active.isEmpty() ? null : active.getFirst();
    }
}
