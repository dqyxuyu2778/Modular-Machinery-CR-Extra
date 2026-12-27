package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.capability.status.ExecutionStatus;
import cn.howxu.mmcr.api.recipe.ActiveMachineRecipe;
import cn.howxu.mmcr.api.recipe.helper.CraftingStatus;
import cn.howxu.mmcr.internal.block.MachineControllerBlock;
import cn.howxu.mmcr.internal.recipe.FrozenFinishBatch;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.runtime.RecipeCommitLedger;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.logging.LogUtils;
import dev.mmcrextra.api.processing.SettlementHook;
import dev.mmcrextra.api.processing.SettlementHook.Delivery;
import dev.mmcrextra.processing.SettlementState;
import java.util.function.BooleanSupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** MMCR 0.2.6. Native input, plan, commit, failure fencing, save codec and output ledger stay in charge. */
@Mixin(value = CraftingRuntime.class, remap = false)
abstract class SettlementMixin {
    @Shadow @Final private MachineControllerBlockEntity controller;
    @Shadow private ActiveMachineRecipe activeRecipe;
    @Shadow private RecipeCommitLedger ledger;
    @Shadow private FrozenFinishBatch frozenFinish;
    @Shadow private CraftingStatus status;
    @Shadow private CraftingStatus finishBlocked(ExecutionStatus failure) { throw new AssertionError(); }

    @Inject(method = {
            "finishStartPayment(Lcn/howxu/mmcr/internal/runtime/CraftingRuntime$PreparedStart;Lcn/howxu/mmcr/internal/runtime/RecipeCommitLedger;J)Lcn/howxu/mmcr/api/recipe/helper/CraftingStatus;",
            "activatePatternStart(Lcn/howxu/mmcr/internal/runtime/CraftingRuntime$PreparedStart;)Z"
    }, at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/runtime/CraftingRuntime;captureVersions(Lcn/howxu/mmcr/internal/runtime/ControllerRuntimeSnapshot;)V"),
            require = 2, allow = 2)
    private void mmcrExtra$paid(CallbackInfoReturnable<?> ci) {
        var hook = SettlementState.hook(controller, activeRecipe);
        if (hook != null) hook.paid((CraftingRuntime)(Object)this, activeRecipe);
    }

    @Inject(method = {
            "captureVersions(Lcn/howxu/mmcr/internal/runtime/ControllerRuntimeSnapshot;)V",
            "restore(Lcn/howxu/mmcr/api/recipe/ActiveMachineRecipe;Lcn/howxu/mmcr/internal/multiblock/StructureClaimRegistry$ResourceDomain;JJJJLcn/howxu/mmcr/internal/runtime/RecipeCommitLedger;)V"
    }, at = @At("TAIL"), require = 2, allow = 2)
    private void mmcrExtra$bound(CallbackInfo ci) {
        var hook = SettlementState.hook(controller, activeRecipe);
        if (hook != null) hook.bound((CraftingRuntime)(Object)this, activeRecipe);
    }

    // finish() has already set its native reentry fence. Close claims even on a blocked plan or exception.
    @WrapOperation(method = "finish()Lcn/howxu/mmcr/api/recipe/helper/CraftingStatus;", at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/internal/runtime/CraftingRuntime;finishAttempt()Lcn/howxu/mmcr/api/recipe/helper/CraftingStatus;"),
            require = 1, allow = 1)
    private CraftingStatus mmcrExtra$attempt(CraftingRuntime lane, Operation<CraftingStatus> attempt) {
        var order = activeRecipe;
        if (order == null || !order.isFinishPending() || ledger.state().outputPaid()) return attempt.call(lane);
        var hook = SettlementState.hook(controller, order);
        if (hook == null || ledger.state().phase() != RecipeCommitLedger.Phase.WAITING_FINISH
                || !lane.versionsCurrent()) return attempt.call(lane);
        var payment = ledger;
        long epoch = controller.lifecycleEpoch();
        try (var delivery = mmcrExtra$prepare(hook, lane, order)) {
            if (!mmcrExtra$owns(order, payment, epoch)) return status;
            if (delivery == null || delivery.action() == SettlementHook.Action.RETRY) return finishBlocked(null);
            if (delivery.action() == SettlementHook.Action.CANCEL) {
                lane.invalidate();
                return status;
            }
            if (delivery.frozen() != null) frozenFinish = delivery.frozen();
            return attempt.call(lane);
        }
    }

    @Unique private Delivery mmcrExtra$prepare(SettlementHook hook, CraftingRuntime lane, ActiveMachineRecipe order) {
        try {
            return hook.beforeOutput(lane, order);
        } catch (RuntimeException failure) {
            LogUtils.getLogger().error("Unable to validate recipe delivery at {}", controller.getBlockPos(), failure);
            return Delivery.RETRY;
        }
    }

    @Unique private boolean mmcrExtra$owns(ActiveMachineRecipe order, RecipeCommitLedger payment, long epoch) {
        return activeRecipe == order && ledger == payment && controller.lifecycleEpoch() == epoch && !controller.isRemoved();
    }

    // Both successful native commits and beforeFinish.discardOutputs() reach this point.
    @Inject(method = "completeFinish()Lcn/howxu/mmcr/api/recipe/helper/CraftingStatus;", at = @At("HEAD"),
            cancellable = true, require = 1, allow = 1)
    private void mmcrExtra$settle(CallbackInfoReturnable<CraftingStatus> ci) {
        var order = activeRecipe;
        var hook = SettlementState.hook(controller, order);
        if (hook == null) return;
        var payment = ledger;
        long epoch = controller.lifecycleEpoch();
        BooleanSupplier current = () -> mmcrExtra$owns(order, payment, epoch);
        boolean settled = false;
        try {
            settled = SettlementState.settle(order, payment,
                    () -> current.getAsBoolean() && hook.settle((CraftingRuntime)(Object)this, order, current));
        } catch (RuntimeException failure) {
            LogUtils.getLogger().error("External recipe settlement failed at {}", controller.getBlockPos(), failure);
        }
        if (!current.getAsBoolean()) {
            ci.setReturnValue(status);
        } else if (!settled) {
            controller.setChanged();
            ci.setReturnValue(finishBlocked(null));
        }
    }

    // Preserve the order with the original TERMINAL ledger. On retry, native finishAttempt goes
    // straight to completeFinish and cannot re-enter planning, insertion or input payment.
    @ModifyExpressionValue(method = "save(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V",
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/runtime/RecipeCommitLedger$State;outputPaid()Z"),
            require = 1, allow = 1)
    private boolean mmcrExtra$saveUnsettled(boolean paid) {
        return paid && !SettlementState.retain(controller, activeRecipe);
    }

    // A terminal delivery has no input left to route. The old bus may legitimately
    // move during reformation. Never relax the scope of an unpaid or running job.
    @ModifyReturnValue(method = "inputScopeSourcesCurrent()Z", at = @At("RETURN"), require = 1)
    private boolean mmcrExtra$terminalScope(boolean current) {
        return current || ledger.state().outputPaid() && SettlementState.retain(controller, activeRecipe);
    }

    @ModifyExpressionValue(method = "load(Lnet/minecraft/nbt/CompoundTag;Lcn/howxu/mmcr/internal/multiblock/StructureClaimRegistry$ResourceDomain;Lnet/minecraft/core/HolderLookup$Provider;)V",
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/internal/runtime/RecipeCommitLedger$State;outputPaid()Z"),
            require = 1, allow = 1)
    private boolean mmcrExtra$loadUnsettled(boolean paid, @Local ActiveMachineRecipe.LoadResult loaded) {
        return paid && !SettlementState.retain(controller, loaded.recipe());
    }

    @ModifyExpressionValue(method = "load(Lnet/minecraft/nbt/CompoundTag;Lcn/howxu/mmcr/internal/multiblock/StructureClaimRegistry$ResourceDomain;Lnet/minecraft/core/HolderLookup$Provider;)V",
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/api/recipe/ActiveMachineRecipe;loadForPool(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/resources/ResourceLocation;)Lcn/howxu/mmcr/api/recipe/ActiveMachineRecipe$LoadResult;"),
            require = 1, allow = 1)
    private ActiveMachineRecipe.LoadResult mmcrExtra$recoverPaid(ActiveMachineRecipe.LoadResult result,
            @Local(argsOnly = true) CompoundTag saved, @Local(argsOnly = true) HolderLookup.Provider registries,
            @Local ResourceLocation pool) {
        if (result.successful() || !(controller.getBlockState().getBlock() instanceof MachineControllerBlock block)) {
            return result;
        }
        return SettlementState.recoverPaid(result, block.machineId(), saved, registries, pool);
    }
}
