package dev.mmcrextra.mixin;

import cn.howxu.mmcr.client.gui.MachineControllerScreen;
import cn.howxu.mmcr.internal.menu.MachineControllerMenu;
import cn.howxu.mmcr.publicapi.client.ui.ControllerUiSession;
import dev.mmcrextra.api.client.ldlib2.LdController;
import dev.mmcrextra.api.client.ldlib2.LdPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MMCR's standard screen is final and its scroll painter is private. Keep the same instance,
 * per-frame line cache, viewport, tooltip, buttons and slots. Only opted-in screens get a panel.
 */
@Mixin(value = MachineControllerScreen.class, remap = false)
abstract class LdControllerMixin extends AbstractContainerScreen<MachineControllerMenu> implements LdController {
    @Unique private LdPanel mmcrExtra$labels;
    @Shadow private void renderScrollableText(GuiGraphics g, int x, int mouseX, int mouseY) { throw new AssertionError(); }

    private LdControllerMixin(MachineControllerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override public LdPanel mmcrExtra$createPanel(ControllerUiSession session) {
        var panel = new LdPanel(imageWidth, imageHeight);
        panel.root().add("title", titleLabelX, titleLabelY, 160, 10, (g, r, x, y) -> {
            g.pose().pushPose();
            g.pose().scale(.85f, .85f, 1f);
            g.drawString(font, session.snapshot().machineName(), (int)(r.x() / .85f), (int)(r.y() / .85f),
                    -12566957, false);
            g.pose().popPose();
        });
        int bodyY = titleLabelY + 10;
        panel.root().add("details", titleLabelX, bodyY, 160, 125 - bodyY, (g, r, x, y) -> {
            g.pose().pushPose();
            g.pose().scale(.85f, .85f, 1f);
            renderScrollableText(g, (int)(r.x() / .85f), (int)x + leftPos, (int)y + topPos);
            g.pose().popPose();
        });
        mmcrExtra$labels = panel;
        return panel;
    }

    @Inject(method = "renderLabels(Lnet/minecraft/client/gui/GuiGraphics;II)V", at = @At("HEAD"),
            cancellable = true, require = 1, allow = 1)
    private void mmcrExtra$drawLabels(GuiGraphics g, int x, int y, CallbackInfo ci) {
        if (mmcrExtra$labels == null || !mmcrExtra$labels.mounted()) return;
        mmcrExtra$labels.draw(g, x, y, minecraft.getTimer().getGameTimeDeltaPartialTick(false));
        ci.cancel();
    }
}
