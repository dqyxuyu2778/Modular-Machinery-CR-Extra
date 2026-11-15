package dev.mmcrextra.mixin;
import cn.howxu.mmcr.client.model.*;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=RuntimeMachineModelRegistry.class,remap=false)
public abstract class ExtraPatternModelMixin {
 @Inject(method="definition(Lnet/minecraft/world/level/block/Block;)Lcn/howxu/mmcr/client/model/RuntimeBlockModelDefinition;",at=@At("HEAD"),cancellable=true)
 private static void extraModel(Block b,CallbackInfoReturnable<RuntimeBlockModelDefinition> ci){if(b instanceof dev.mmcrextra.pattern.ExtraPatternBlock p)ci.setReturnValue(dev.mmcrextra.client.ExtraPatternModels.definition(p));}
}
