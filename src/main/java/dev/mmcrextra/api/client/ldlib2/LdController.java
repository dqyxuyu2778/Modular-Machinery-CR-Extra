package dev.mmcrextra.api.client.ldlib2;

import cn.howxu.mmcr.client.gui.MachineControllerScreen;
import cn.howxu.mmcr.internal.menu.MachineControllerMenu;
import cn.howxu.mmcr.publicapi.client.ui.ControllerUiSession;
import cn.howxu.mmcr.publicapi.event.RegisterControllerUisEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Opt in a regular (non-factory) MMCR controller. Its stock screen remains the menu and scroll owner. */
public interface LdController {
    static void register(RegisterControllerUisEvent event, ResourceLocation machine) {
        event.register(machine, context -> {
            context.session().slots().setPlayerInventoryVisible(true);
            var screen = new MachineControllerScreen((MachineControllerMenu)context.menu(),
                    context.inventory(), context.title());
            if ((Object)screen instanceof LdController host) {
                var panel = host.mmcrExtra$createPanel(context.session());
                panel.mount(screen);
                panel.view().setTickWhileRending(true);
                context.session().onClosed(Minecraft.getInstance(), panel::close);
            }
            return screen;
        });
    }

    LdPanel mmcrExtra$createPanel(ControllerUiSession session);
}
