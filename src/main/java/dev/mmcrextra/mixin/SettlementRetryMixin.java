package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.runtime.RecipeCommitLedger;
import dev.mmcrextra.processing.SettlementState;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** MMCR only wakes a blocked finish on output capacity. External conditions need a bounded fallback. */
@Mixin(targets = "cn.howxu.mmcr.internal.runtime.ControllerRecipeRuntime$Process", remap = false)
abstract class SettlementRetryMixin {
    @Shadow @Final private CraftingRuntime lane;
    @Shadow @Final private ServerLevel level;
    @Shadow abstract void schedule(long tick);

    @Inject(method = "waitForChange()V", at = @At("TAIL"), require = 1, allow = 1)
    private void mmcrExtra$retryExternalCondition(CallbackInfo ci) {
        if (!lane.finishPending() || lane.failure() == null
                || lane.ledger().state().phase() == RecipeCommitLedger.Phase.ERROR_PAUSED) return;
        var reason = lane.failure().reason();
        if (!BuiltinFailureReasons.BEHAVIOR_BEFORE_FINISH_CANCELLED.equals(reason)
                && !BuiltinFailureReasons.FINISH.equals(reason)) return;
        if (SettlementState.hook(lane.controller(), lane.activeRecipe()) != null) {
            schedule(level.getGameTime() + 20L);
        }
    }
}
