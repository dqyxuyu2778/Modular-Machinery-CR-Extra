package dev.mmcrextra.api.client.ldlib2;

import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.GUIContext;
import dev.vfyjxf.taffy.style.TaffyPosition;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/**
 * Client-only LDLib2 surface in MMCR panel coordinates. One tree per screen init or JEI layout.
 * The host owns the original menu, all inventory slots, tooltip and carried stack rendering.
 * Resolve this package only after checking that LDLib2 is installed.
 */
public final class LdPanel implements AutoCloseable {
    @FunctionalInterface
    public interface Paint {
        void draw(GuiGraphics graphics, Region region, double mouseX, double mouseY);
    }

    /** Absolute position within the parent. Drawing and contains() use panel-local coordinates. */
    public static final class Region extends UIElement {
        private final Paint paint;

        private Region(String id, int left, int top, int width, int height, Paint paint) {
            this.paint = paint;
            setId(id);
            layout(l -> l.positionType(TaffyPosition.ABSOLUTE).left(left).top(top).width(width).height(height));
            setAllowHitTest(false);
            setOverflowVisible(true);
        }

        public Region add(String id, int left, int top, int width, int height, Paint paint) {
            var child = new Region(id, left, top, width, height, paint);
            addChild(child);
            return child;
        }

        public int x() { return Math.round(getPositionX()); }
        public int y() { return Math.round(getPositionY()); }
        public int width() { return Math.round(getSizeWidth()); }
        public int height() { return Math.round(getSizeHeight()); }
        public boolean contains(double x, double y) { return isIntersectWithPoint(x, y); }

        /** Consume clicks on a display without creating an inventory slot or sending a payload. */
        public Region shield() {
            setAllowHitTest(true);
            return this;
        }

        public Region onPress(IntConsumer handler) {
            shield();
            addEventListener(UIEvents.MOUSE_DOWN, event -> {
                if (isActiveInHierarchy()) handler.accept(event.button);
            });
            return this;
        }

        @Override public void drawBackgroundAdditional(GUIContext context) {
            if (paint != null) paint.draw(context.graphics, this, context.localMouseX, context.localMouseY);
        }
    }

    private final int width, height;
    private final Region root;
    private ModularUI ui;
    private int heldButtons;
    private int activeButton = -1;

    public LdPanel(int width, int height) {
        this.width = width;
        this.height = height;
        root = new Region("panel", 0, 0, width, height, null);
    }

    public Region root() { return root; }

    /** Call after adding elements. Never install as a second screen or a second container menu. */
    public void mount(Screen owner) {
        if (ui != null) throw new IllegalStateException("Panel is already mounted");
        ui = ModularUI.of(UI.of(root));
        ui.setAllowDebugMode(false);
        ui.setDrawTooltips(false);
        ui.setDrawDrag(false);
        ui.setTickWhileRending(false);
        if (owner != null) ui.setScreen(owner);
        ui.init(width, height);
    }

    public boolean mounted() { return ui != null; }
    ModularUI view() { return ui; }

    public void tick() { ui.tick(); }

    /** Pose already includes the vanilla container origin. LDLib2 inverts it for local hit tests. */
    public void draw(GuiGraphics g, int screenX, int screenY, float partial) {
        ui.getWidget().render(g, screenX, screenY, partial);
    }

    /** Reserve both ends of a consumed click, including secondary buttons and guarded sidebars. */
    public boolean shieldPress(int button) {
        if (button < 0 || button >= Integer.SIZE) return false;
        heldButtons |= 1 << button;
        return true;
    }

    public boolean press(double x, double y, int button, int left, int top) {
        ui.refreshHoveredElement((float)(x - left), (float)(y - top));
        if (ui.getLastHoveredElement() == null || !shieldPress(button)) return false;
        if (activeButton == -1) {
            activeButton = button;
            ui.getWidget().mouseClicked(x, y, button);
        }
        return true;
    }

    public boolean dragging(int button) {
        return button >= 0 && button < Integer.SIZE && (heldButtons & (1 << button)) != 0;
    }

    /** A gesture begun on a real slot must always finish on the vanilla container. */
    public boolean release(double x, double y, int button, int left, int top) {
        if (!dragging(button)) return false;
        heldButtons &= ~(1 << button);
        if (button == activeButton) {
            activeButton = -1;
            ui.refreshHoveredElement((float)(x - left), (float)(y - top));
            ui.getWidget().mouseReleased(x, y, button);
        }
        return true;
    }

    @Override public void close() {
        if (ui != null) {
            ui.onRemoved();
            ui = null;
        }
        activeButton = -1;
        heldButtons = 0;
    }
}
