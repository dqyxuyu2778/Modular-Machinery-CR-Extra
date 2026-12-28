package dev.mmcrextra.integration.cei.client;

import dev.mmcrextra.api.enchant.EnchantData;
import dev.mmcrextra.api.enchant.IndustrialEnchanting;
import dev.mmcrextra.api.enchant.StatRange;
import dev.mmcrextra.integration.client.jei.EnchantStatBar;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfusingRecipe;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfusionStats;

/** Below CEI's unchanged 177x66 animation and real ingredient slots. One widget per JEI layout. */
public final class InfusionJei implements IRecipeWidget {
    private static final int ROWS = 3;
    public static final int ADDED_HEIGHT = ROWS * EnchantStatBar.HEIGHT + 2;
    private static final ScreenRectangle AREA = new ScreenRectangle(3, 67, EnchantStatBar.WIDTH, ROWS * EnchantStatBar.HEIGHT);
    private record Row(ResourceLocation key, StatRange range, @Nullable StatRange conflict) {}

    private final ResourceLocation recipeId;
    private final InfusionStats stats;
    private final List<Row> rows = new ArrayList<>(ROWS);
    private long revision = Long.MIN_VALUE;

    public static void attach(IRecipeExtrasBuilder builder, RecipeHolder<InfusingRecipe> recipe) {
        builder.addWidget(new InfusionJei(recipe));
    }

    private InfusionJei(RecipeHolder<InfusingRecipe> recipe) {
        this.recipeId = recipe.id();
        this.stats = recipe.value().getParams().getStats();
    }

    private void update() {
        EnchantData data = IndustrialEnchanting.client();
        if (revision == data.version()) return;
        revision = data.version();
        rows.clear();
        var conditions = data.infusion(recipeId).ranges();
        nativeStat(IndustrialEnchanting.ETERNA, stats.eterna(), conditions);
        nativeStat(IndustrialEnchanting.QUANTA, stats.quanta(), conditions);
        nativeStat(IndustrialEnchanting.ARCANA, stats.arcana(), conditions);
    }

    private void nativeStat(ResourceLocation id, float value, Map<ResourceLocation, StatRange> conditions) {
        // Use the actual industrial minimum. CEI caps a converted table recipe at the table
        // maximum instead of rejecting it there. Only explicit industrial bounds are strict.
        var condition = conditions.get(id);
        double min = Double.parseDouble(Float.toString(value));
        if (condition != null && condition.min() != null) min = Math.max(min, condition.min());
        Double max = condition == null ? null : condition.max();
        if (max != null && max < min) {
            // An impossible combination still has two real conditions. Do not fabricate a valid interval.
            rows.add(new Row(id, new StatRange(min, null), new StatRange(null, max)));
        } else rows.add(new Row(id, new StatRange(min, max), null));
    }

    @Override public ScreenPosition getPosition() { return AREA.position(); }
    @Override public ScreenRectangle getScreenRectangle() { return AREA; }

    @Override public void drawWidget(GuiGraphics gui, double mouseX, double mouseY) {
        update();
        for (int n = 0; n < rows.size(); n++) {
            var row = rows.get(n);
            EnchantStatBar.draw(gui, row.key, row.range, 0, n * EnchantStatBar.HEIGHT);
        }
    }

    @Override public void getTooltip(ITooltipBuilder tooltip, double mouseX, double mouseY) {
        if (mouseY < 0 || mouseY >= ROWS * EnchantStatBar.HEIGHT) return;
        update();
        var row = rows.get((int) mouseY / EnchantStatBar.HEIGHT);
        tooltip.addAll(EnchantStatBar.tooltip(row.key, row.range));
        // Keep the contradictory upper bound visible on the same stat, without a fourth row.
        if (row.conflict != null) tooltip.add(EnchantStatBar.tooltip(row.key, row.conflict).getLast());
    }
}
