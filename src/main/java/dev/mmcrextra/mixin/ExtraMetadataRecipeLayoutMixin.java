package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.jei.JeiDisplayEntry;
import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import cn.howxu.mmcr.compat.jei.MachineRecipeLayout;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.mmcrextra.api.client.jei.RecipePages;
import dev.mmcrextra.integration.client.jei.ExtraRecipeMetadata;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Metadata is planned before any pool-specific frame adjustments. */
@Mixin(value = MachineRecipeLayout.class, remap = false)
public abstract class ExtraMetadataRecipeLayoutMixin {
    @Shadow private static List<Integer> metadataRowHeights(MachineRecipeDisplay display, List<JeiDisplayEntry> entries,
                                                             int detailCount) { throw new AssertionError(); }
    @Shadow private static List<MachineRecipeLayout.MetadataPage> metadataPages(List<Integer> rows, int y,
                                                                                int capacity) { throw new AssertionError(); }

    @ModifyReturnValue(method = "metadataRowHeights", at = @At("RETURN"))
    private static List<Integer> extra$rows(List<Integer> original, MachineRecipeDisplay recipe,
                                             List<JeiDisplayEntry> entries, int detailCount) {
        if (!ExtraRecipeMetadata.applies(recipe)) return original;
        var rows = new ArrayList<>(original);
        ExtraRecipeMetadata.rows(recipe, rows);
        return rows;
    }

    @ModifyReturnValue(method = "informationTextY", at = @At("RETURN"))
    private int extra$information(int original, MachineRecipeDisplay recipe) {
        return original + ExtraRecipeMetadata.height(recipe);
    }

    // Cap both the regular viewport and the environment branch before MMCR paginates
    // whole rows. Custom layouts own their dimensions and transfer button coordinates.
    @ModifyExpressionValue(method = "forDisplay(Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;I)Lcn/howxu/mmcr/compat/jei/MachineRecipeLayout;",
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/compat/jei/MachineRecipeLayout;categoryHeight(I)I"),
            require = 2, allow = 2)
    private static int extra$industrialHeight(int height, MachineRecipeDisplay recipe, int scale) {
        var pool = recipe.recipePoolId();
        return RecipePages.layout(pool) == null ? ExtraRecipeMetadata.fitIndustrialHeight(pool, height) : height;
    }

    @ModifyExpressionValue(method = "forDisplay(Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;I)Lcn/howxu/mmcr/compat/jei/MachineRecipeLayout;",
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/compat/jei/MachineRecipeLayout;transferButtonYForGuiScale(I)I"),
            require = 1, allow = 1)
    private static int extra$industrialTransferY(int y, MachineRecipeDisplay recipe, int scale) {
        var pool = recipe.recipePoolId();
        return RecipePages.layout(pool) == null ? ExtraRecipeMetadata.fitIndustrialHeight(pool, y + 15) - 15 : y;
    }

    @ModifyReturnValue(method = "forDisplay(Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;I)Lcn/howxu/mmcr/compat/jei/MachineRecipeLayout;",
            at = @At("RETURN"), require = 1, allow = 1)
    private static MachineRecipeLayout extra$layout(MachineRecipeLayout original, MachineRecipeDisplay recipe, int scale) {
        var layout = extra$pages(recipe, original);
        var custom = RecipePages.layout(recipe.recipePoolId());
        return custom == null ? layout : custom.layout(recipe, scale, layout);
    }

    @Unique
    private static MachineRecipeLayout extra$pages(MachineRecipeDisplay recipe, MachineRecipeLayout layout) {
        // MMCR already used our extended row heights for a real pager. Avoid constructing it twice.
        int viewport = layout.metadataViewportHeight();
        if (!layout.metadataPages().isEmpty() || viewport < 32 || !ExtraRecipeMetadata.applies(recipe)) return layout;
        // In 0.2.6 informationTextY is the exclusive bottom of every native row plus our extension.
        // Fits need no second entries() projection. Reuse MMCR's exact whole-row planner for overflow.
        if (layout.informationTextY(recipe) <= layout.metadataViewportY() + viewport - 2) return layout;
        int count = 1 + recipe.energyInputs().size() + recipe.energyOutputs().size() + layout.detailRows().size();
        var rows = metadataRowHeights(recipe, recipe.entries(), count);
        int total = 0;
        for (int height : rows) total += height;
        if (total <= viewport - 2) return layout;
        var pages = metadataPages(rows, layout.metadataViewportY(), viewport - 14);
        return new MachineRecipeLayout(layout.width(), layout.height(), layout.inputs(), layout.outputs(), layout.arrow(),
                layout.sourceTextLines(), layout.manaRows(), pages, layout.metadataViewportY(), viewport,
                layout.durationTextX(), layout.hostRequirementTextY(), layout.durationTextY(), layout.transferButtonX(),
                layout.transferButtonY(), layout.detailRows());
    }
}
