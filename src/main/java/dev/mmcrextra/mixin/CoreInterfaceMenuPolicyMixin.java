package dev.mmcrextra.mixin;
import appeng.helpers.InterfaceLogicHost;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.InterfaceMenuSlots;
import dev.mmcrextra.integration.MECorePortEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Extend MMCR's host eligibility; the actual menu and amount screen remain native. */
@Mixin(InterfaceMenuSlots.class)
public class CoreInterfaceMenuPolicyMixin {
 @Inject(method="canSetAmount",at=@At("HEAD"),cancellable=true)
 private static void eotp$nativeAmounts(InterfaceLogicHost host,int slot,CallbackInfoReturnable<Boolean> cir){if(host instanceof MECorePortEntity p)cir.setReturnValue(p.supportsMark()&&slot>=0&&slot<p.getConfig().size());}
}
