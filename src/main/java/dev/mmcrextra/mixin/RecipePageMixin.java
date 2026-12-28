package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.jei.MachineRecipeCategory;
import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.mmcrextra.api.client.jei.RecipePages;
import dev.mmcrextra.integration.client.jei.ExtraRecipeMetadata;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IScalableDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep MMCR's category identity, transfer handler, bookmarks and original fallback path. */
@Mixin(value = MachineRecipeCategory.class, remap = false)
abstract class RecipePageMixin {
    @Shadow @Final private ResourceLocation poolId;
    @Shadow public abstract int getWidth();
    @Shadow public abstract int getHeight();

    @ModifyReturnValue(method = "getWidth()I", at = @At("RETURN"))
    private int extra$pageWidth(int original) {
        var layout = RecipePages.layout(poolId);
        return layout == null ? original : layout.width(original);
    }

    @ModifyReturnValue(method = "getHeight()I", at = @At("RETURN"))
    private int extra$pageHeight(int original) {
        var layout = RecipePages.layout(poolId);
        return layout == null ? ExtraRecipeMetadata.fitIndustrialHeight(poolId, original) : layout.height(original);
    }

    @ModifyReturnValue(method = "pageBackground()Lmezz/jei/api/gui/drawable/IScalableDrawable;", at = @At("RETURN"))
    private IScalableDrawable extra$pageBackground(IScalableDrawable original) {
        var layout = RecipePages.layout(poolId);
        return layout == null ? original : layout.background(original);
    }

    @Inject(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void extra$setRecipe(IRecipeLayoutBuilder builder, MachineRecipeDisplay display, IFocusGroup focuses, CallbackInfo ci) {
        var page = RecipePages.page(poolId, display.recipeId());
        if (page == null) return;
        int width = getWidth(), height = getHeight();
        if (!page.matches(poolId, display, width, height)) return;
        page.setRecipe(builder, display, focuses, width, height);
        ci.cancel();
    }

    @Inject(method = "createRecipeExtras(Lmezz/jei/api/gui/widgets/IRecipeExtrasBuilder;Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void extra$createRecipeExtras(IRecipeExtrasBuilder builder, MachineRecipeDisplay display, IFocusGroup focuses, CallbackInfo ci) {
        var page = RecipePages.page(poolId, display.recipeId());
        if (page != null) {
            int width = getWidth(), height = getHeight();
            if (page.matches(poolId, display, width, height)) {
                page.createRecipeExtras(builder, display, focuses, width, height);
                ci.cancel();
                return;
            }
        }
        ExtraRecipeMetadata.compactExtras(builder, display);
    }

    @Inject(method = "draw(Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/client/gui/GuiGraphics;DD)V",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void extra$draw(MachineRecipeDisplay display, IRecipeSlotsView slots, GuiGraphics graphics,
                            double mouseX, double mouseY, CallbackInfo ci) {
        var page = RecipePages.page(poolId, display.recipeId());
        if (page == null) return;
        int width = getWidth(), height = getHeight();
        if (!page.matches(poolId, display, width, height)) return;
        page.draw(display, slots, graphics, mouseX, mouseY, width, height);
        ci.cancel();
    }

    @Inject(method = "getTooltip(Lmezz/jei/api/gui/builder/ITooltipBuilder;Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;DD)V",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void extra$getTooltip(ITooltipBuilder tooltip, MachineRecipeDisplay display, IRecipeSlotsView slots,
                                  double mouseX, double mouseY, CallbackInfo ci) {
        var page = RecipePages.page(poolId, display.recipeId());
        if (page == null) return;
        int width = getWidth(), height = getHeight();
        if (!page.matches(poolId, display, width, height)) return;
        page.getTooltip(tooltip, display, slots, mouseX, mouseY, width, height);
        ci.cancel();
    }
}
