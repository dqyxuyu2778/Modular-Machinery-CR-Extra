package dev.mmcrextra.api.client.ldlib2;

import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import com.lowdragmc.lowdraglib2.integration.xei.jei.ModularUIJEIWidget;
import dev.mmcrextra.api.client.jei.RecipePage;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;

/**
 * Optional MMCR page with a layout-owned LDLib2 foreground. JEI draws category.draw(), then
 * real slots, then widgets. Leave the opaque backing in draw() and all ingredients in setRecipe().
 * This display-only widget never intercepts JEI input or registers a global embedded UI.
 */
public interface LdRecipePage extends RecipePage {
    void build(LdPanel.Region root, MachineRecipeDisplay display, int width, int height);

    @Override
    default void createRecipeExtras(IRecipeExtrasBuilder builder, MachineRecipeDisplay display,
                                    IFocusGroup focuses, int width, int height) {
        var panel = new LdPanel(width, height);
        build(panel.root(), display, width, height);
        panel.mount(null);
        builder.addWidget(new ModularUIJEIWidget(panel.view()));
    }
}
