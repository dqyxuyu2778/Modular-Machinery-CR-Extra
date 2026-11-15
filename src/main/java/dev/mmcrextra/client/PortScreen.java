package dev.mmcrextra.client;
import dev.mmcrextra.menu.PortMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
/** MMCR native background and inventory positions, without ghost slots or network/structure status. */
public final class PortScreen extends AbstractContainerScreen<PortMenu> {
 private int biomePage;
 private net.minecraft.client.gui.components.Button previousPage,nextPage;
 private boolean biome(){return menu.host.portKind.family().equals("biome");}
 private int pages(){return Math.max(1,(Math.max(0,menu.lines.size()-1)+4)/5);}
 @Override protected void init(){super.init();if(menu.host instanceof dev.mmcrextra.batch.BatchHatch){String[] labels={"-200","-20","+20","+200"};for(int i=0;i<4;i++){final int id=200+i;addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal(labels[i]),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}).bounds(leftPos+10+i*40,topPos+91,38,18).build());}}if(biome()){previousPage=addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("<"),b->biomePage=Math.max(0,biomePage-1)).bounds(leftPos+12,topPos+110,18,12).build());nextPage=addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal(">"),b->biomePage=Math.min(pages()-1,biomePage+1)).bounds(leftPos+146,topPos+110,18,12).build());}}
 private static final ResourceLocation TEXTURE=ResourceLocation.parse("mmcr:textures/gui/guicontroller_large.png");
 public PortScreen(PortMenu menu,Inventory inv,Component title){super(menu,inv,title);imageHeight=214;inventoryLabelY=-1000;}
 @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
  g.blit(TEXTURE,leftPos,topPos,0,0,176,214,256,256);
 }
 @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,12,12,0x404040,false);if(biome()){
  biomePage=Math.min(biomePage,pages()-1);previousPage.visible=nextPage.visible=pages()>1;previousPage.active=biomePage>0;nextPage.active=biomePage<pages()-1;
  if(!menu.lines.isEmpty())g.drawString(font,menu.lines.getFirst(),12,30,0x404040,false);
  for(int row=0;row<5;row++){int index=1+biomePage*5+row;if(index>=menu.lines.size())break;var wrapped=font.split(menu.lines.get(index),152);if(!wrapped.isEmpty())g.drawString(font,wrapped.getFirst(),12,43+row*13,0x404040,false);}
  if(pages()>1)g.drawCenteredString(font,Component.literal((biomePage+1)+" / "+pages()),88,112,0x404040);
  return;
 }if(menu.host.portKind.worldSensor()){
  int y=30;for(var line:menu.lines)for(var wrapped:font.split(line,152)){if(y>108)return;g.drawString(font,wrapped,12,y,0x404040,false);y+=13;}return;
 }for(int i=0;i<Math.min(6,menu.lines.size());i++){if(menu.host.portKind.family().equals("radiation")){var wrapped=font.split(menu.lines.get(i),152);if(!wrapped.isEmpty())g.drawString(font,wrapped.getFirst(),12,30+i*13,0x404040,false);}else g.drawString(font,font.plainSubstrByWidth(menu.lines.get(i).getString(),152),12,30+i*13,0x404040,false);}}
 @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(biome()&&x>=leftPos+8&&x<leftPos+168&&y>=topPos+28&&y<topPos+124&&dy!=0){biomePage=Math.clamp(biomePage-(int)Math.signum(dy),0,pages()-1);return true;}return super.mouseScrolled(x,y,dx,dy);}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);renderTooltip(g,mx,my);if(biome()&&mx>=leftPos+12&&mx<leftPos+164&&my>=topPos+43&&my<topPos+108){int row=(my-topPos-43)/13,index=1+biomePage*5+row;if(row<5&&index<menu.lines.size())g.renderComponentHoverEffect(font,menu.lines.get(index).getStyle(),mx,my);}}
}

