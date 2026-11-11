package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.spiritus.SpiritusChunk;
import dev.mmcrextra.integration.spiritus.*;
import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
/** Recipe amounts rendered with Neo Vitae's SpiritusAuraElement atlas and five-row geometry.
 * The HUD itself reads the player's chunk, so only its rendering geometry is adapted here.
 * No synthetic ingredients, recipe slots, search entries, or AE pattern materials are registered.
 */
public final class SpiritusJei {
 public static final int HEIGHT=50;
 public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("neovitae","textures/hud/bars.png");
 public static final List<SpiritusType> ORDER=List.of(SpiritusType.RAW,SpiritusType.RUINA,SpiritusType.INVICTUS,SpiritusType.NIHILUM,SpiritusType.VINDICTA);
 public static boolean applies(MachineRecipeDisplay r){return r.recipe().requirements().stream().anyMatch(SpiritusRequirement.class::isInstance);}
 public static double amount(MachineRecipeDisplay r,SpiritusType type){return r.recipe().requirements().stream().filter(SpiritusRequirement.class::isInstance).map(SpiritusRequirement.class::cast).filter(v->v.spiritus()==type).mapToDouble(SpiritusRequirement::amount).sum();}
 public static int top(MachineRecipeDisplay r,MachineRecipeLayout l){return l.informationTextY(r)-ExtraRecipeMetadata.height(r);}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){
  if(!applies(r))return;
  int x=4,y=top(r,l)+2;g.blit(TEXTURE,x,y,0,210,80,46,256,256);
  for(int row=0;row<ORDER.size();row++){
   int i=row+1,offset=i>3?i-3:3-i,maxWidth=(30-2*offset)*2;
   double required=amount(r,ORDER.get(row));
   int width=required>0?Math.max(1,(int)(maxWidth*Math.min(1,required/SpiritusChunk.MAX_SPIRITUS))):0;
   if(width>0)g.blit(TEXTURE,x+2*offset+10,y+4*i+10,2*offset+84,4*i+220,width,2,256,256);
  }
  var needed=ORDER.stream().filter(t->amount(r,t)>0).toList();
  Component label=needed.size()==1?SpiritusAccess.name(needed.getFirst()):Component.translatable("jei.mmcr_extra.spiritus.title");
  Component value=needed.size()==1?Component.translatable("jei.mmcr_extra.spiritus.amount",SpiritusAccess.format(amount(r,needed.getFirst()))):Component.translatable("jei.mmcr_extra.spiritus.hover");
  g.drawString(Minecraft.getInstance().font,label,88,y+10,0xFFFFFF,false);
  g.drawString(Minecraft.getInstance().font,value,88,y+23,0xCCCCCC,false);
 }
 public static List<Component> tooltip(MachineRecipeDisplay r,SpiritusType type){
  double value=amount(r,type);
  return List.of(SpiritusAccess.name(type),value>0?Component.translatable("jei.mmcr_extra.spiritus.amount",SpiritusAccess.format(value)).withStyle(ChatFormatting.GRAY):Component.translatable("jei.mmcr_extra.spiritus.none").withStyle(ChatFormatting.GRAY));
 }
 public static void appendTooltip(ITooltipBuilder t,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y){
  if(!applies(r)||x<4||x>l.width()-4)return;
  double local=y-top(r,l)-2;if(local<0||local>=46)return;
  int row=(int)Math.floor((local-13)/4);
  if(x<=84&&row>=0&&row<5){tooltip(r,ORDER.get(row)).forEach(t::add);return;}
  t.add(Component.translatable("jei.mmcr_extra.spiritus.title"));
  for(var type:ORDER)if(amount(r,type)>0)t.add(SpiritusAccess.name(type).copy().append(": ").append(SpiritusAccess.format(amount(r,type))));
 }
}
