package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.capability.status.*;
import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.api.recipe.helper.CraftingStatus;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import dev.mmcrextra.botania.PortalCondition;
import dev.mmcrextra.botania.PortalIndex;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** MMCR checks EnvironmentCondition at admission. Recheck continuous gates before a lane may debit a tick. */
@Mixin(value=CraftingRuntime.class,remap=false)
abstract class PortalRuntimeMixin {
    @Shadow public abstract MachineControllerBlockEntity controller();
    @Shadow public abstract MachineRecipe recipe();
    @Shadow private ExecutionStatus failure(FailureReason reason, FailurePhase phase, Map<String,String> details) { throw new AssertionError(); }
    @Shadow private CraftingStatus waiting(ExecutionStatus result) { throw new AssertionError(); }

    // MMCR normally schedules a single completion deadline for lanes with no per-tick costs.
    // The deadline bypasses beginTickAttempt and cannot notice a portal closing mid-craft.
    // Only continuous portal lanes need MMCR's normal per-tick dispatch. All others keep the clock.
    @Inject(method="timerOnly",at=@At("RETURN"),cancellable=true)
    private void mmcrExtra$needsGateTicks(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        var current = recipe();
        if (current == null) return;
        for (var requirement : current.environmentRequirements()) {
            if (requirement instanceof PortalCondition gate && gate.continuous()) {
                cir.setReturnValue(false);
                return;
            }
        }
    }

    @Inject(method="beginTickAttempt", at=@At(value="NEW", target="cn/howxu/mmcr/internal/runtime/CraftingRuntime$TickAttempt"), cancellable=true)
    private void mmcrExtra$checkGate(CallbackInfoReturnable<Boolean> cir) {
        var current = recipe();
        if (current == null || current.environmentRequirements().isEmpty()) return;
        for (var condition : current.environmentRequirements()) {
            if (!(condition instanceof PortalCondition gate) || !gate.continuous()) continue;
            var controller = controller();
            var level = controller.getLevel();
            if (level != null && PortalIndex.near(level.dimension().location(),controller.getBlockPos(),gate.radius())) continue;
            waiting(failure(PortalCondition.CLOSED,FailurePhase.PER_TICK, Map.of("radius",Integer.toString(gate.radius()))));
            cir.setReturnValue(false);
            return;
        }
    }
}

