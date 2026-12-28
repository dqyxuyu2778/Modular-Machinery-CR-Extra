package dev.mmcrextra.mixin.cei;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.mmcrextra.integration.cei.client.InfusionJei;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.shadowsoffire.apothic_enchanting.table.infusion.InfusionRecipe;
import mezz.jei.api.helpers.ICodecHelper;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfusingRecipe;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.integration.jei.category.InfusingCategory;

/** CEI registers a display copy of each Apothic recipe under the original ID. On
 * history/bookmark restore JEI resolves that ID against the vanilla recipe manager,
 * which correctly returns the original. Reapply CEI's conversion only on this tab.
 * The inherited JEI codec has no category decorator hook; retain its wire format. */
@Mixin(value = InfusingCategory.class, remap = false)
abstract class InfusingCategoryMixin implements IRecipeCategory<RecipeHolder<InfusingRecipe>> {
    // JEI decorators run too late to suppress CEI's text. At this field read the machine, arrows
    // and shadow are complete. Replace only the final three labels with one JEI-owned widget.
    @Inject(method = "draw(Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/client/gui/GuiGraphics;DD)V",
            at = @At(value = "FIELD", target = "Lplus/dragons/createenchantmentindustry/integration/apothic_enchanting/integration/jei/category/InfusingCategory;TEXTURES:Lnet/minecraft/resources/ResourceLocation;", ordinal = 0),
            cancellable = true, require = 1, allow = 1)
    private void mmcrExtra$endBeforeText(CallbackInfo ci) {
        ci.cancel();
    }

    @ModifyReturnValue(method = "getHeight()I", at = @At("RETURN"), require = 1, allow = 1)
    private int mmcrExtra$allowGauges(int original) {
        return original + InfusionJei.ADDED_HEIGHT;
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<InfusingRecipe> recipe,
                                   IFocusGroup focuses) {
        InfusionJei.attach(builder, recipe);
    }

    @Override
    public Codec<RecipeHolder<InfusingRecipe>> getCodec(ICodecHelper helper, IRecipeManager manager) {
        return helper.<RecipeHolder<?>>getRecipeHolderCodec().comapFlatMap(holder -> {
            if (holder.value() instanceof InfusingRecipe nativeRecipe)
                return DataResult.success(new RecipeHolder<>(holder.id(), nativeRecipe));
            if (holder.value() instanceof InfusionRecipe)
                return DataResult.success(InfusingRecipe.createDisplayRecipe(holder));
            return DataResult.error(() -> "Unsupported industrial infusion recipe " + holder.id());
        }, holder -> holder);
    }
}
