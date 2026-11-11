package dev.mmcrextra.mixin;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.client.jei.ExtraRecipeMetadata;
import java.util.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** The conditions are drawn as native-style metadata, not fallback text or ingredient slots. */
@Mixin(value=MachineRecipeDisplay.class,remap=false)
public abstract class ExtraMetadataRecipeDisplayMixin {
 @Inject(method="entries",at=@At("RETURN"),cancellable=true)
 private void extra$metadataOnly(CallbackInfoReturnable<List<JeiDisplayEntry>> cir){var entries=cir.getReturnValue();if(entries.stream().anyMatch(e->ExtraRecipeMetadata.replaces(e)))cir.setReturnValue(entries.stream().filter(e->!ExtraRecipeMetadata.replaces(e)).toList());}
}
