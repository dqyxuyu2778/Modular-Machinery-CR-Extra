package dev.mmcrextra.mixin;

import dev.mmcrextra.botania.RevivedClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "cn.howxu.mmcr.Client", remap = false)
abstract class RevivedClientMixin {
    @Inject(method = "invokeBotaniaClientRegistration", at = @At("HEAD"), cancellable = true)
    private static void mmcrExtra$client(String method, Class<?> type, Object event, CallbackInfo ci) {
        if (RevivedClient.register(event)) ci.cancel();
    }
}
