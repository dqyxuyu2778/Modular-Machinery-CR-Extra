package dev.mmcrextra.client;
import dev.mmcrextra.menu.PortMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
/** MMCR native background and inventory positions, without ghost slots or network/structure status. */
public final class PortScreen extends AbstractContainerScreen<PortMenu> {
 private static final ResourceLocation TEXTURE=ResourceLocation.parse("mmcr:textures/gui/guicontroller_large.png");
 public PortScreen(PortMenu menu,Inventory inv,Component title){super(menu,inv,title);imageHeight=214;inventoryLabelY=-1000;}
 @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
  g.blit(TEXTURE,leftPos,topPos,0,0,176,214,256,256);
 }
 @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,12,12,0x404040,false);for(int i=0;i<Math.min(6,menu.lines.size());i++)g.drawString(font,font.plainSubstrByWidth(menu.lines.get(i).getString(),152),12,30+i*13,0x404040,false);}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);renderTooltip(g,mx,my);}
}

