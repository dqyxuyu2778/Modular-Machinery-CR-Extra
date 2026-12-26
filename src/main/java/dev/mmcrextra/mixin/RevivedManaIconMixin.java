package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.botania.client.ManaJeiAdapter;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import velrondevs.botania.registry.BotaniaBlocks;

/** Keep MMCR's own label, precision and rendering in both JEI layouts.
 * Revived registers its creative pool under a different id from upstream Botania. */
@Mixin(value=ManaJeiAdapter.class,remap=false)
abstract class RevivedManaIconMixin {
    @ModifyExpressionValue(method="detailRow", at=@At(value="FIELD",
            target="Lcn/howxu/mmcr/compat/botania/BotaniaManaIds;CREATIVE_POOL:Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation mmcrExtra$creativePool(ResourceLocation upstream) {
        return BuiltInRegistries.ITEM.getKey(BotaniaBlocks.creativePool.asItem());
    }
}

