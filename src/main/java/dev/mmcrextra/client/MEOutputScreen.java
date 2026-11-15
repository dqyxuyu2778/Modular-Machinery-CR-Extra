package dev.mmcrextra.client;
public final class MEOutputScreen extends appeng.client.gui.AEBaseScreen<dev.mmcrextra.menu.MEOutputMenu> {
 public MEOutputScreen(dev.mmcrextra.menu.MEOutputMenu menu,net.minecraft.world.entity.player.Inventory inv,net.minecraft.network.chat.Component title){super(menu,inv,title,appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/mmcr_extra/me_port.json"));}
 @Override public void drawBG(net.minecraft.client.gui.GuiGraphics g,int x,int y,int mx,int my,float partial){super.drawBG(g,x,y,mx,my,partial);g.fill(x+7,y+20,x+169,y+70,0xffc6c6c6);}
 public static void register(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e){e.register(dev.mmcrextra.integration.me.MERegistration.OUTPUT_MENU.get(),MEOutputScreen::new);}
}
