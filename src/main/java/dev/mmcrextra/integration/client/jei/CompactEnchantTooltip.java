package dev.mmcrextra.integration.client.jei;

import cn.howxu.mmcr.compat.jei.recipe.layout.FixedRecipeLayout;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

/** Scrolling only inside the summary row. The fixed MMCR grids and transfer button stay native. */
final class CompactEnchantTooltip implements IRecipeWidget, IJeiGuiEventListener {
    private final ScreenRectangle area;
    private final List<List<Component>> pages = new ArrayList<>();
    private int page;

    static void attach(IRecipeExtrasBuilder builder, FixedRecipeLayout fixed, List<Component> labels) {
        var widget = new CompactEnchantTooltip(fixed, labels);
        builder.addWidget(widget);
        if (widget.pages.size() > 1) builder.addGuiEventListener(widget);
    }

    private CompactEnchantTooltip(FixedRecipeLayout layout, List<Component> labels) {
        // 0.2.6 FixedRecipeLayout: grid y=8, cell=18, 2px gap, text rows=10, transfer x=149.
        int lastRowY = 8 + 18 * (layout == FixedRecipeLayout.SMALL ? 2 : 3) + 2 + (layout.textRows() - 1) * 10;
        area = new ScreenRectangle(8, lastRowY, 149 - 2 - 8, 10);
        var mc = Minecraft.getInstance();
        int width = Math.max(100, mc.getWindow().getGuiScaledWidth() / 3);
        // Leave room above and below the pointer for JEI's frame and page indicator.
        int height = Math.clamp(mc.getWindow().getGuiScaledHeight() / 3, 50, 120);
        int start = 0, used = 0;
        for (int i = 0; i < labels.size(); i++) {
            int lineHeight = mc.font.wordWrapHeight(labels.get(i), width) + 1;
            if (used + lineHeight > height && i > start) {
                pages.add(List.copyOf(labels.subList(start, i)));
                used = 0;
                start = i;
            }
            used += lineHeight;
        }
        pages.add(List.copyOf(labels.subList(start, labels.size())));
    }

    @Override public ScreenPosition getPosition() { return area.position(); }
    @Override public ScreenRectangle getScreenRectangle() { return area; }
    @Override public ScreenRectangle getArea() { return area; }

    @Override public void getTooltip(ITooltipBuilder tooltip, double x, double y) {
        tooltip.addAll(pages.get(page));
        if (pages.size() > 1) tooltip.add(Component.translatable(
                "gui.mmcr_extra.enchant.scroll", page + 1, pages.size()).withStyle(ChatFormatting.GRAY));
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy == 0 || pages.size() < 2) return false;
        page = Math.clamp(page + (dy < 0 ? 1 : -1), 0, pages.size() - 1);
        return true;
    }
}
