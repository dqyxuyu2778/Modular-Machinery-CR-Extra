package dev.mmcrextra.mixin;

import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.client.PatternInterfaceScreen;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.PatternInterfaceMenu;
import dev.mmcrextra.client.ExtraPatternScreen;
import dev.mmcrextra.pattern.ExtraPatternMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=PatternInterfaceScreen.class,remap=false)
public abstract class PatternPageScreenMixin extends PatternProviderScreen<PatternInterfaceMenu> {
    protected PatternPageScreenMixin(PatternInterfaceMenu menu, Inventory inv, Component title, ScreenStyle style) {
        super(menu,inv,title,style);
    }
    @Inject(method="<init>",at=@At("TAIL"))
    private void extra$button(PatternInterfaceMenu owner,Inventory inv,Component title,ScreenStyle style,CallbackInfo ci) {
        var data=ExtraPatternMenu.of(owner);
        if (data!=null && data.pages()>1) addToLeftToolbar(ExtraPatternScreen.pageButton(owner,data));
    }
    @Inject(method="init",at=@At("TAIL"))
    private void extra$layout(CallbackInfo ci) {
        var data=ExtraPatternMenu.of(getMenu());
        if (data == null) return;
        if (data.pages() > 1) ExtraPatternScreen.layout(data);
        // The EAE background is 245 px tall. At 240 logical pixels the tab's
        // negative y-offset would clip its hit area. Keep native anchors otherwise.
        for (var child : children()) {
            if (child instanceof appeng.client.gui.widgets.TabButton tab && tab.getY() < 0)
                tab.setY(0);
        }
        extra$visiblePage = -1;
    }
    @org.spongepowered.asm.mixin.Unique private int extra$visiblePage = -1;

    @Inject(method="updateBeforeRender", at=@At("TAIL"))
    private void extra$pageTitle(CallbackInfo ci) {
        var data = ExtraPatternMenu.of(getMenu());
        if (data == null || data.pages() <= 1 || extra$visiblePage == data.page()) return;
        extra$visiblePage = data.page();
        setTextContent("interface_config", Component.translatable(
                "gui.mmcr_extra.pattern_page", data.page() + 1, data.pages()));
    }
}
