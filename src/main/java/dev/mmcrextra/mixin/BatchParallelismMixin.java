package dev.mmcrextra.mixin;
import cn.howxu.mmcr.internal.runtime.ComponentRuntime;
import cn.howxu.mmcr.api.machine.Machine;
import dev.mmcrextra.batch.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=ComponentRuntime.class,remap=false)
public abstract class BatchParallelismMixin {
 @Inject(method="modifierList",at=@At("RETURN"),cancellable=true)
 private void batchParallelRecipe(CallbackInfoReturnable<java.util.List<cn.howxu.mmcr.api.machine.modifier.MachineModifier>> ci){if(BatchSupport.maxTime((ComponentRuntime)(Object)this)>0){var list=new java.util.ArrayList<>(ci.getReturnValue());list.add(cn.howxu.mmcr.api.machine.modifier.MachineModifier.parallelized(true));ci.setReturnValue(java.util.List.copyOf(list));}}
 @Inject(method="maxParallelism",at=@At("RETURN"),cancellable=true)
 private void batchBudget(Machine m,CallbackInfoReturnable<Long> ci){if(!BatchSupport.readingBase()&&m!=null&&BatchSupport.maxTime((ComponentRuntime)(Object)this)>0)ci.setReturnValue(BatchMath.multiply(ci.getReturnValue(),BatchMath.MAX_FACTOR));}
}
