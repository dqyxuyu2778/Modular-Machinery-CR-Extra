package dev.mmcrextra.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.PatternInterfaceCraftingMachine;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.HostedPatternInventory;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.mmcrextra.pattern.BufferedHost;
import dev.mmcrextra.pattern.BufferedPatternQueue;
import dev.mmcrextra.pattern.ExtraPatternKind;
import dev.mmcrextra.pattern.SensorAdmission;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PatternInterfaceCraftingMachine.class, remap = false)
public abstract class BufferedCraftingMixin {
    @Shadow @Final private PatternInterfaceBlockEntity host;
    @Shadow private boolean accepting;
    @Shadow static boolean validInputs(IPatternDetails details, KeyCounter[] inputs, Level level) { throw new AssertionError(); }
    @Shadow static List<MachineOutput> outputs(List<GenericStack> stacks) { throw new AssertionError(); }

    @Unique private BufferedPatternQueue extra$buffer() {
        return host.kind() instanceof ExtraPatternKind kind && kind.buffered()
                ? ((BufferedHost)(Object)host).extraQueue() : null;
    }

    @Unique private boolean extra$canBuffer(List<MachineOutput> hints) {
        return !hints.isEmpty() && SensorAdmission.canBuffer(host.hostedControllers(), hints, host.getBlockPos());
    }

    @Inject(method = "pushPattern", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void extra$enqueue(IPatternDetails pattern, KeyCounter[] inputs, Direction direction,
            CallbackInfoReturnable<Boolean> ci) {
        var queue = extra$buffer();
        // Only this queue's exact input array may take the native replay path. Nested senders must wait.
        if (queue == null || queue.isHandoff(inputs)) return;
        if (accepting || !queue.hasRoom() || !(host.getLevel() instanceof ServerLevel level)
                || !level.getServer().isSameThread() || inputs == null || inputs.length > BufferedPatternQueue.KEY_LIMIT) {
            ci.setReturnValue(false);
            return;
        }
        accepting = true;
        try {
            ci.setReturnValue(validInputs(pattern, inputs, level) && extra$canBuffer(outputs(pattern.getOutputs()))
                    && queue.offer(host, pattern, inputs));
        } finally {
            accepting = false;
        }
    }

    @Inject(method = "suggestPatternCopies", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void extra$quote(IPatternDetails pattern, KeyCounter[] unit, long max, CallbackInfoReturnable<Long> ci) {
        var queue = extra$buffer();
        if (queue == null) return;
        if (max <= 0 || accepting || unit == null || unit.length > BufferedPatternQueue.KEY_LIMIT
                || !(host.getLevel() instanceof ServerLevel level)
                || !level.getServer().isSameThread() || !queue.open(host.hostedPatterns())) {
            ci.setReturnValue(0L);
            return;
        }
        // FIRST rejects a second direct payment before upstream even evaluates the inputs.
        // A buffered port can still hold one new submission behind it.
        var group = host.hostedPatterns().group(pattern.getDefinition());
        if (group != null && group.gate() == HostedPatternInventory.Gate.FIRST) {
            ci.setReturnValue(host.acceptingHostedInputs() && validInputs(pattern, unit, level)
                    && extra$canBuffer(outputs(pattern.getOutputs())) ? 1L : 0L);
        }
    }

    // The final return is reached only after native input validation and output conversion.
    // Keep bulk quotes intact and reuse their hints when the lane is temporarily occupied.
    @ModifyReturnValue(method = "suggestPatternCopies", at = @At("TAIL"), require = 1, allow = 1)
    private long extra$occupiedLane(long copies, @Local List<MachineOutput> hints) {
        return copies == 0L && host.kind() instanceof ExtraPatternKind kind && kind.buffered()
                && extra$canBuffer(hints) ? 1L : copies;
    }
}
