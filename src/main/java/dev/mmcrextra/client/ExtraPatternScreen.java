package dev.mmcrextra.client;

import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.IconButton;
import appeng.client.gui.Icon;
import dev.mmcrextra.pattern.ExtraPatternMenu;
import dev.mmcrextra.pattern.PatternExpansion;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.client.PatternInterfaceScreen;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.PatternInterfaceMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.List;

public final class ExtraPatternScreen {
    private ExtraPatternScreen() {}
    public static void register(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) {
        e.<PatternInterfaceMenu, PatternInterfaceScreen>register(PatternExpansion.MENU.get(), (menu,inventory,title) -> {
            var pages = ExtraPatternMenu.of(menu);
            var style = pages != null && pages.pageSize()==36
                    ? "/screens/ex_pattern_provider.json" : "/screens/pattern_provider.json";
            return new PatternInterfaceScreen(menu,inventory,title,StyleManager.loadStyleDoc(style));
        });
    }
    public static IconButton pageButton(PatternInterfaceMenu menu,ExtraPatternMenu pages) {
        return new IconButton(button -> {
            var mc=Minecraft.getInstance();
            int step = net.minecraft.client.gui.screens.Screen.hasShiftDown() ? -1 : 1;
            if (mc.gameMode != null && mc.player != null && mc.player.containerMenu == menu)
                mc.gameMode.handleInventoryButtonClick(menu.containerId,
                        ExtraPatternMenu.PAGE + Math.floorMod(pages.page() + step, pages.pages()));
        }) {
            @Override protected Icon getIcon(){return net.minecraft.client.gui.screens.Screen.hasShiftDown() ? Icon.ARROW_LEFT : Icon.ARROW_RIGHT;}
            @Override public List<Component> getTooltipMessage(){
                return List.of(Component.translatable("gui.mmcr_extra.pattern_page",pages.page()+1,pages.pages()),
                        Component.translatable("gui.mmcr_extra.pattern_page_hint").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        };
    }
    public static void layout(ExtraPatternMenu data) {
        // Replicate the positions resolved by the native style (including resource-pack overrides).
        var slots=data.patterns();
        for (int i=data.pageSize();i<slots.size();i++){
            var anchor=slots.get(i%data.pageSize());
            var extra=(dev.mmcrextra.mixin.ExtraSlotPositionAccessor)(Object)slots.get(i);
            extra.extraX(anchor.x);
            extra.extraY(anchor.y);
        }
    }
}
