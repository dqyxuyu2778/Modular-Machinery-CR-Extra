package dev.mmcrextra.mixin;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.client.jei.ExtraRecipeMetadata;
import net.minecraft.client.gui.GuiGraphics;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=MachineRecipeCategory.class,remap=false)
public abstract class ExtraMetadataRecipePresentationMixin {
 @Inject(method="drawMetadata",at=@At("TAIL"))
 private void extra$bars(MachineRecipeDisplay recipe,MachineRecipeLayout layout,GuiGraphics graphics,CallbackInfo ci){ExtraRecipeMetadata.draw(recipe,layout,graphics);}
 @Inject(method="metadataTooltip",at=@At("TAIL"))
 private void extra$hover(ITooltipBuilder tooltip,MachineRecipeDisplay recipe,MachineRecipeLayout layout,double x,double y,CallbackInfo ci){ExtraRecipeMetadata.appendTooltip(tooltip,recipe,layout,x,y);}
}
