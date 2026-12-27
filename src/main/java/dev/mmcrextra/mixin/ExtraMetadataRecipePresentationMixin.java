package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.jei.MachineRecipeCategory;
import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import cn.howxu.mmcr.compat.jei.MachineRecipeLayout;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.mmcrextra.api.client.jei.RecipePages;
import dev.mmcrextra.integration.client.jei.AuraJei;
import dev.mmcrextra.integration.client.jei.ExtraRecipeMetadata;
import java.util.List;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MachineRecipeCategory.class, remap = false)
public abstract class ExtraMetadataRecipePresentationMixin {
    @Inject(method = "drawMetadata", at = @At("TAIL"), require = 1, allow = 1)
    private void extra$bars(MachineRecipeDisplay recipe, MachineRecipeLayout layout, GuiGraphics graphics,
                            CallbackInfo ci) {
        ExtraRecipeMetadata.draw(recipe, layout, graphics);
    }

    @Inject(method = "metadataTooltip", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void extra$layoutTooltip(ITooltipBuilder tooltip, MachineRecipeDisplay recipe, MachineRecipeLayout layout,
                                      double x, double y, CallbackInfo ci) {
        var route = RecipePages.layout(recipe.recipePoolId());
        if (route != null && route.metadataTooltip(tooltip, recipe, layout, x, y)) ci.cancel();
    }

    // Only the first Row.tooltip() comes from detailRows. The other two are native mana rows.
    // MMCR returns immediately after a hit, so this filtering must precede the terminal hook.
    @ModifyExpressionValue(method = "metadataTooltip", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcn/howxu/mmcr/compat/jei/RecipeDetails$Row;tooltip()Ljava/util/List;"),
            require = 1, allow = 1)
    private List<Component> extra$auraCell(List<Component> original, ITooltipBuilder tooltip,
            MachineRecipeDisplay recipe, MachineRecipeLayout layout, double x, double y) {
        return ModList.get().isLoaded("thaumaturge") ? AuraJei.at(original, x - layout.durationTextX()) : original;
    }

    @Inject(method = "metadataTooltip", at = @At("TAIL"), require = 1, allow = 1)
    private void extra$hover(ITooltipBuilder tooltip, MachineRecipeDisplay recipe, MachineRecipeLayout layout,
                             double x, double y, CallbackInfo ci) {
        ExtraRecipeMetadata.appendTooltip(tooltip, recipe, layout, x, y);
    }
}
