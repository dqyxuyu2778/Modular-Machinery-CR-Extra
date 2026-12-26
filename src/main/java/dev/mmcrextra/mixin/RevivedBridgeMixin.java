package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.botania.BotaniaBridge;
import cn.howxu.mmcr.compat.botania.BotaniaBridgeBootstrap;
import dev.mmcrextra.botania.RevivedBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Selected only when the installed botania file contains the Revived API. */
@Mixin(value = BotaniaBridgeBootstrap.class, remap = false)
abstract class RevivedBridgeMixin {
    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private static void mmcrExtra$selectRevived(CallbackInfoReturnable<BotaniaBridge> result) {
        result.setReturnValue(new RevivedBridge());
    }
}
