package dev.mmcrextra.mixin;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import dev.mmcrextra.integration.CoreOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=MachineOutput.class,remap=false)
public interface CoreOutputMixin {
 @Inject(method="aggregationKey",at=@At("HEAD"),cancellable=true)
 private static void eotpKey(MachineOutput output,CallbackInfoReturnable<MachineOutput.AggregationKey> ci){if(output instanceof CoreOutput o)ci.setReturnValue(new MachineOutput.AggregationKey(o.outputType(),o.identity(),null));else if(output instanceof dev.mmcrextra.integration.meteor.MeteorOutput o)ci.setReturnValue(new MachineOutput.AggregationKey(o.outputType(),o.identity(),null));}
 @Inject(method="withScaledAmount",at=@At("HEAD"),cancellable=true)
 private static void eotpAmount(MachineOutput output,long n,float chance,CallbackInfoReturnable<MachineOutput> ci){if(output instanceof CoreOutput o)ci.setReturnValue(o.scaled(n,chance));else if(output instanceof dev.mmcrextra.integration.meteor.MeteorOutput o)ci.setReturnValue(o.scaled(n,chance));}
}
