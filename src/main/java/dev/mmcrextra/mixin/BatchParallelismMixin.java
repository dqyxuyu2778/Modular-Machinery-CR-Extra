package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.machine.Machine;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.internal.runtime.ComponentRuntime;
import dev.mmcrextra.batch.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

@Mixin(value = ComponentRuntime.class, remap = false)
public abstract class BatchParallelismMixin implements BatchIndex.Owner {
    @Unique private volatile BatchIndex extra$batches = BatchIndex.EMPTY;
    @Override public BatchIndex extra$batchIndex() { return extra$batches; }

    @Inject(method = "replaceComponents", at = @At("RETURN"))
    private void extra$index(CallbackInfoReturnable<Boolean> cir) {
        extra$batches = BatchIndex.bind((ComponentRuntime)(Object)this);
    }

    @Inject(method = "modifierList", at = @At("RETURN"), cancellable = true)
    private void extra$modifiers(CallbackInfoReturnable<List<MachineModifier>> cir) {
        if (extra$batches == BatchIndex.EMPTY) return;
        var base = cir.getReturnValue();
        var modifiers = extra$batches.modifiers(base);
        if (base != modifiers) cir.setReturnValue(modifiers);
    }

    @Inject(method = "maxParallelism", at = @At("RETURN"), cancellable = true)
    private void extra$budget(Machine machine, CallbackInfoReturnable<Long> cir) {
        if (machine != null && extra$batches != BatchIndex.EMPTY && !BatchSupport.readingBase()
                && extra$batches.maximum() > 0)
            cir.setReturnValue(BatchMath.multiply(cir.getReturnValue(), BatchMath.MAX_FACTOR));
    }
}
