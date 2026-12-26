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
  int y=top(recipe,layout);
  for(int i=0;i<3;i++) drawStat(recipe, g, i, y + i*10);
 }
 private static void drawStat(MachineRecipeDisplay recipe, GuiGraphics g, int i, int y) {
   var texture=InfusionRecipeCategory.TEXTURES;
   // enchanting_jei.png bakes an opaque #c6c6c6 GUI around each icon and
   // trough. Draw only their silhouettes so either MMCR layout shows through.
   int v = 25 + i * 10;
   g.blit(texture, 7, y+1, 7, v+1, 3, 1, 256, 256);
   g.blit(texture, 6, y+2, 6, v+2, 5, 1, 256, 256);
   g.blit(texture, 5, y+3, 5, v+3, 7, 3, 256, 256);
   g.blit(texture, 6, y+6, 6, v+6, 5, 1, 256, 256);
   g.blit(texture, 7, y+7, 7, v+7, 3, 1, 256, 256);
   g.blit(texture, 57, y+2, 57, v+2, 108, 1, 256, 256);
   g.blit(texture, 56, y+3, 56, v+3, 110, 3, 256, 256);
   g.blit(texture, 57, y+6, 57, v+6, 108, 1, 256, 256);
   var bounds=range(recipe,ORDER[i]);int length=InfusionRecipeCategory.getBarLength((float)bounds[0]);
   g.drawString(Minecraft.getInstance().font,ORDER[i].displayName(),16,y+1,COLORS[i],false);
   int end=InfusionRecipeCategory.getBarLength((float)bounds[1]);
   RenderSystem.enableBlend();
   RenderSystem.defaultBlendFunc();
   if(length>0)g.blit(texture,56,y+2,0,56+i*5,length,5,256,256);
   if(end>length)g.blit(texture,56+length,y+2,length,90+i*5,end-length,5,256,256);
   RenderSystem.disableBlend();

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
 static void compact(MachineRecipeDisplay display, List<RecipeDetails.Row> rows) {
  for (int row = 0; row < ORDER.length; ++row) {
   final int i = row;
   var stat = ORDER[i];
   if (display.recipe().requirements().stream().noneMatch(r -> r instanceof ApotheosisRequirement a && a.stat() == stat)) continue;
   rows.add(new RecipeDetails.Row(stat.displayName(), null, tooltip(display, stat), (g, x, y, width) -> {
    float scale = Math.min(1F, width / 166F);
    g.pose().pushPose();
    g.pose().translate(x,y,0);
    g.pose().scale(scale, scale, 1F);
    drawStat(display, g, i, 0);
    g.pose().popPose();
   }));
  }
 }
}
