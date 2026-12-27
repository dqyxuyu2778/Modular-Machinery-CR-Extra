package dev.mmcrextra.api.client.jei;

import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import cn.howxu.mmcr.compat.jei.MachineRecipeLayout;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IScalableDrawable;

/**
 * One category has a single frame, even with multiple recipes. Prefer MMCR's
 * RegisterJeiRecipeLayoutsEvent for its standard sizes. These hooks retain the native
 * measurements unless a pool needs a different frame or BIG layout.
 */
public interface RecipePageLayout {
    default int width(int nativeWidth) { return nativeWidth; }
    default int height(int nativeHeight) { return nativeHeight; }
    default IScalableDrawable background(IScalableDrawable nativeBackground) { return nativeBackground; }

    /** Return true only for a hit owned by this layout, before native detail and energy rows. */
    default boolean metadataTooltip(ITooltipBuilder tooltip, MachineRecipeDisplay display,
                                    MachineRecipeLayout layout, double x, double y) {
        return false;
    }

    /** Applied to the physical pool after MMCR and Extra have planned metadata pagination. */
    default MachineRecipeLayout layout(MachineRecipeDisplay display, int guiScale, MachineRecipeLayout original) {
        return original;
    }
}
