package dev.mmcrextra.mixin;
import cn.howxu.mmcr.client.model.*;
import dev.mmcrextra.integration.CorePortBlock;
import dev.mmcrextra.client.CorePortModels;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=RuntimeMachineModelRegistry.class,remap=false)
public abstract class CorePortModelMixin {
 @Inject(method="definition(Lnet/minecraft/world/level/block/Block;)Lcn/howxu/mmcr/client/model/RuntimeBlockModelDefinition;",at=@At("HEAD"),cancellable=true)
 private static void eotpPortModel(Block block,CallbackInfoReturnable<RuntimeBlockModelDefinition> ci){if(block instanceof CorePortBlock port)ci.setReturnValue(CorePortModels.definition(port));}
}
