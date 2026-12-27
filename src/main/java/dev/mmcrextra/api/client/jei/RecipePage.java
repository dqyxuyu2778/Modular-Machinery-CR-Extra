package dev.mmcrextra.api.client.jei;

import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * A complete client-side view inside MMCR's existing category. A matching view owns all four
 * callbacks, including intentional empty extras or tooltips. The native JEI slots still render
 * and handle their own tooltips. Do not retain the display, builders or client world.
 */
public interface RecipePage {
    /** Pure guard for custom data and supported sizes. False restores the entire MMCR page. */
    default boolean matches(ResourceLocation category, MachineRecipeDisplay display, int width, int height) {
        return true;
    }

    void setRecipe(IRecipeLayoutBuilder builder, MachineRecipeDisplay display, IFocusGroup focuses,
                   int width, int height);

    default void createRecipeExtras(IRecipeExtrasBuilder builder, MachineRecipeDisplay display, IFocusGroup focuses,
                                    int width, int height) {}

    default void draw(MachineRecipeDisplay display, IRecipeSlotsView slots, GuiGraphics graphics,
                      double mouseX, double mouseY, int width, int height) {}

    default void getTooltip(ITooltipBuilder tooltip, MachineRecipeDisplay display, IRecipeSlotsView slots,
                            double mouseX, double mouseY, int width, int height) {}
}
