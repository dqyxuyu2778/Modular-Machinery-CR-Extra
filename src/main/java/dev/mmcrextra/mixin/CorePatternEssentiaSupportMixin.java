package dev.mmcrextra.mixin;
import appeng.helpers.patternprovider.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Adapt the foreign resource integration without replacing AE/MMCR crafting execution. */
@Mixin(value=PatternProviderLogic.class,priority=1100,remap=false)
public abstract class CorePatternEssentiaSupportMixin {
 @Shadow @Final private PatternProviderLogicHost host;
 @Inject(method="essentiaSupportEnabled",at=@At("RETURN"),cancellable=true,remap=false)
 private void eotp$mmcrSupport(CallbackInfoReturnable<Boolean> cir){cir.setReturnValue(dev.mmcrextra.compat.CorePatternEssentiaSupport.supported(cir.getReturnValue(),host));}
}
