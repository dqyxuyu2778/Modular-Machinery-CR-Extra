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
 public static int top(MachineRecipeDisplay r,MachineRecipeLayout l){return l.informationTextY(r)-ExtraRecipeMetadata.height(r)+ExtraRecipeMetadata.biomeHeight(r)+ExtraRecipeMetadata.lumenHeight(r);}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){
  if(!applies(r))return;
  int x=4,y=top(r,l)+2;g.blit(TEXTURE,x,y,0,210,80,46,256,256);
  for(int row=0;row<ORDER.size();row++){
   int i=row+1,offset=i>3?i-3:3-i,maxWidth=(30-2*offset)*2;
   double required=amount(r,ORDER.get(row));
   int width=required>0?Math.max(1,(int)(maxWidth*Math.min(1,required/SpiritusChunk.MAX_SPIRITUS))):0;
   if(width>0)g.blit(TEXTURE,x+2*offset+10,y+4*i+10,2*offset+84,4*i+220,width,2,256,256);
  }

 }
 public static List<Component> tooltip(MachineRecipeDisplay r,SpiritusType type){
  double value=amount(r,type);
  return List.of(SpiritusAccess.name(type),value>0?Component.translatable("jei.mmcr_extra.spiritus.amount",SpiritusAccess.format(value)).withStyle(ChatFormatting.GRAY):Component.translatable("jei.mmcr_extra.spiritus.none").withStyle(ChatFormatting.GRAY));
 }
 public static void appendTooltip(ITooltipBuilder t,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y){
  if(!applies(r))return;
  double local=y-top(r,l)-2;
  int row=(int)Math.floor((local-13)/4);
  if(row<0||row>=5)return;
  int i=row+1,offset=i>3?i-3:3-i;
  int left=4+2*offset+10,right=left+(30-2*offset)*2;
  // Only the five bar rows are interactive, never the ornament or surrounding empty area.
  if(x>=left&&x<right)tooltip(r,ORDER.get(row)).forEach(t::add);
 }
 static void compact(MachineRecipeDisplay display, List<RecipeDetails.Row> rows) {
  for (var type : ORDER) {
   if (amount(display, type) <= 0) continue;
   var info = tooltip(display, type);
   rows.add(new RecipeDetails.Row(info.getFirst().copy().append("  ").append(info.get(1)), null, info));
  }
 }
}
