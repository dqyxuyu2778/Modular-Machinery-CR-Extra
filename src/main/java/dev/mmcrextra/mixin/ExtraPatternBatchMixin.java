package dev.mmcrextra.mixin;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.PatternBatchPlanning;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import dev.mmcrextra.pattern.ExtraPatternKind;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=PatternBatchPlanning.class,remap=false)
public abstract class ExtraPatternBatchMixin {
 @Inject(method="isBatchHost",at=@At("RETURN"),cancellable=true)
 private static void ordinaryExtensions(PatternProviderLogicHost host,CallbackInfoReturnable<Boolean> ci){if(host instanceof PatternInterfaceBlockEntity h&&h.kind() instanceof ExtraPatternKind k&&!k.buffered())ci.setReturnValue(true);}
}
