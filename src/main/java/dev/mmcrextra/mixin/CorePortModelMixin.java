package dev.mmcrextra.mixin;

import cn.howxu.mmcr.client.model.RuntimeBlockModelDefinition;
import cn.howxu.mmcr.client.model.RuntimeMachineModelRegistry;
import cn.howxu.mmcr.internal.block.IOPortBlock;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.mmcrextra.client.CorePortModels;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extra only supplies missing definitions. Leave MMCR and externally owned port styles alone. */
@Mixin(value = RuntimeMachineModelRegistry.class, remap = false)
abstract class CorePortModelMixin {
    @ModifyReturnValue(method = "definition(Lnet/minecraft/world/level/block/Block;)Lcn/howxu/mmcr/client/model/RuntimeBlockModelDefinition;",
            at = @At("RETURN"), require = 1, allow = 1)
    private static RuntimeBlockModelDefinition mmcrExtra$port(RuntimeBlockModelDefinition original, Block block) {
        return original == null && block instanceof IOPortBlock port ? CorePortModels.missing(port) : original;
    }
}
