package dev.mmcrextra.integration.client.jei;

import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.apotheosis.*;
import dev.shadowsoffire.apothic_enchanting.compat.InfusionRecipeCategory;
import dev.shadowsoffire.apothic_enchanting.util.TooltipUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;

/** Recipe metadata only: no synthetic ingredients, slots, or pattern materials. */
public final class ApotheosisJei {
 public static final int HEIGHT=34;
 private static final ApotheosisStat[] ORDER={ApotheosisStat.ETERNA,ApotheosisStat.QUANTA,ApotheosisStat.ARCANA};
 private static final int[] COLORS={4044093,16536660,0xA800A8};
 private static final ChatFormatting[] STYLES={ChatFormatting.GREEN,ChatFormatting.RED,ChatFormatting.DARK_PURPLE};
 public static boolean applies(MachineRecipeDisplay recipe){return recipe.recipe().requirements().stream().anyMatch(ApotheosisRequirement.class::isInstance);}
 public static double[] range(MachineRecipeDisplay recipe,ApotheosisStat stat){double min=0,max=100;for(var requirement:recipe.recipe().requirements())if(requirement instanceof ApotheosisRequirement r&&r.stat()==stat){min=Math.max(min,r.minimum());max=Math.min(max,r.maximum());}return new double[]{min,max};}
 public static int top(MachineRecipeDisplay recipe,MachineRecipeLayout layout){return layout.informationTextY(recipe)-HEIGHT-ExtraRecipeMetadata.radiationHeight(recipe)-ExtraRecipeMetadata.emberHeight(recipe);}
 public static void draw(MachineRecipeDisplay recipe,MachineRecipeLayout layout,GuiGraphics g){
  if(!applies(recipe))return;
  int y=top(recipe,layout);var texture=InfusionRecipeCategory.TEXTURES;
  // Use the native infusion texture's three icon/bar rows without the enchantment button.
  g.blit(texture,0,y,0,25,166,30,256,256);
  for(int i=0;i<3;i++){
   var bounds=range(recipe,ORDER[i]);int length=InfusionRecipeCategory.getBarLength((float)bounds[0]);
   g.drawString(Minecraft.getInstance().font,ORDER[i].displayName(),16,y+1+i*10,COLORS[i],false);
   if(length>0)g.blit(texture,56,y+2+i*10,0,56+i*5,length,5,256,256);
   int rangeLength=InfusionRecipeCategory.getBarLength((float)Math.max(0,bounds[1]-bounds[0]));
   RenderSystem.enableBlend();
   if(rangeLength>0)g.blit(texture,56+length,y+2+i*10,length,90+i*5,rangeLength,5,256,256);
   RenderSystem.disableBlend();
  }
 }
 public static List<Component> tooltip(MachineRecipeDisplay recipe,ApotheosisStat stat){
  var b=range(recipe,stat);int row=Arrays.asList(ORDER).indexOf(stat);var result=new ArrayList<Component>();
  result.add(stat.displayName().copy().withStyle(STYLES[row]));
  String key=stat==ApotheosisStat.ETERNA?"eterna":"percent";
  if(b[0]==b[1])result.add(TooltipUtil.lang("info",key+"_exact",ApotheosisStat.format(b[0]),100).withStyle(ChatFormatting.GRAY));
  else {result.add(TooltipUtil.lang("info",key+"_at_least",ApotheosisStat.format(b[0]),100).withStyle(ChatFormatting.GRAY));result.add(TooltipUtil.lang("info",key+"_at_most",ApotheosisStat.format(b[1]),100).withStyle(ChatFormatting.GRAY));}
  return List.copyOf(result);
 }
 public static void appendTooltip(ITooltipBuilder tooltip,MachineRecipeDisplay recipe,MachineRecipeLayout layout,double x,double y){
  if(!applies(recipe)||x<4||x>166)return;int row=(int)Math.floor((y-top(recipe,layout))/10);
  if(row>=0&&row<3)tooltip(recipe,ORDER[row]).forEach(tooltip::add);
 }
}
