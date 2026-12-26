package dev.mmcrextra.client;

import cn.howxu.mmcr.client.gui.ControllerScreenTextComposer;
import cn.howxu.mmcr.client.gui.ControllerScreenTextComposer.VisualLine;
import cn.howxu.mmcr.client.gui.ControllerTextLine;
import cn.howxu.mmcr.client.gui.IsolationToggleButton;
import cn.howxu.mmcr.client.gui.StyledButton;
import cn.howxu.mmcr.internal.menu.InputIsolationMenuState;
import dev.mmcrextra.batch.BatchHatch;
import dev.mmcrextra.menu.PortMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/** MMCR's text viewport constructor is package-private. Share the public formatter and controls. */
public final class PortScreen extends AbstractContainerScreen<PortMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.parse("mmcr:textures/gui/guicontroller_large.png");
    private static final int INK = ControllerTextLine.DEFAULT_COLOR;
    private static final float SCALE = 0.85F;
    private static final int BODY_Y = 24, STEP = 10, WIDTH = 154;
    private final boolean batch;
    private int page;
    private StyledButton previous, next;
    private IsolationToggleButton isolation;
    private List<Component> rendered;
    private List<VisualLine> rows = List.of();

    public PortScreen(PortMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 213;
        inventoryLabelY = imageHeight - 94;
        titleLabelX = 11;
        titleLabelY = 11;
        batch = menu.host instanceof BatchHatch;
    }

    private void send(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override protected void init() {
        super.init();
        rendered = null;
        isolation = addRenderableWidget(new IsolationToggleButton(leftPos - 18, topPos + 1,
                Component.translatable("mmcr.input_isolation.button"), menu.inputIsolation()::enabled, b -> {
            send(menu.inputIsolation().enabled() ? InputIsolationMenuState.DISABLE : InputIsolationMenuState.ENABLE);
            b.setFocused(false);
        }));
        isolation.updateState(menu.inputIsolation(), false);
        if (batch) {
            for (int i = 0; i < 4; ++i) {
                final int delta = PortMenu.batchDelta(i), id = PortMenu.BATCH_BASE + i;
                addRenderableWidget(new StyledButton(leftPos + 10 + i * 40, topPos + 99, 36, 18,
                        Component.literal((delta > 0 ? "+" : "") + delta), b -> send(id)));
            }
        }
        int y = topPos + (batch ? 79 : 107);
        previous = addRenderableWidget(new StyledButton(leftPos + 11, y, 18, 14,
                Component.literal("<"), b -> selectPage(page - 1)));
        next = addRenderableWidget(new StyledButton(leftPos + 147, y, 18, 14,
                Component.literal(">"), b -> selectPage(page + 1)));
        refresh();
    }

    @Override protected void containerTick() {
        super.containerTick();
        isolation.updateState(menu.inputIsolation(), false);
    }

    private int perPage() { return batch ? 5 : 8; }
    private int pages() { return Math.max(1, (rows.size() + perPage() - 1) / perPage()); }
    private void selectPage(int requested) {
        page = Math.clamp(requested, 0, pages() - 1);
        previous.visible = next.visible = pages() > 1;
        previous.active = page > 0;
        next.active = page + 1 < pages();
    }

    private void refresh() {
        if (rendered == menu.lines) return;
        rendered = menu.lines;
        rows = ControllerScreenTextComposer.wrap(font,
                rendered.stream().map(c -> new ControllerTextLine(c, INK)).toList(), (int) (WIDTH / SCALE));
        selectPage(page);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.pose().pushPose();
        g.pose().scale(SCALE, SCALE, 1F);
        int x = (int) (titleLabelX / SCALE);
        g.drawString(font, font.substrByWidth(title, (int) (WIDTH / SCALE)).getString(), x, (int) (titleLabelY / SCALE), INK, false);
        int first = page * perPage();
        for (int i = first; i < Math.min(first + perPage(), rows.size()); ++i) {
            var line = rows.get(i);
            g.drawString(font, line.text(), x, (int) ((BODY_Y + STEP * (i - first)) / SCALE), line.color(), false);
        }
        if (pages() > 1) {
            String counter = (page + 1) + " / " + pages();
            g.drawString(font, counter, (int) (88 / SCALE) - font.width(counter) / 2,
                    (int) ((batch ? 82 : 110) / SCALE), INK, false);
        }
        g.pose().popPose();
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (pages() > 1 && x >= leftPos + 8 && x < leftPos + 168 && y >= topPos + BODY_Y
                && y < topPos + (batch ? 96 : 124) && dy != 0) {
            selectPage(page - (int) Math.signum(dy));
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        refresh();
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
        if (mx < leftPos + titleLabelX || mx >= leftPos + titleLabelX + WIDTH) return;
        int y = my - topPos - BODY_Y;
        if (y < 0 || y >= perPage() * STEP) return;
        int index = page * perPage() + y / STEP;
        if (index < rows.size()) g.renderComponentHoverEffect(font, rows.get(index).source().text().getStyle(), mx, my);
    }
}
