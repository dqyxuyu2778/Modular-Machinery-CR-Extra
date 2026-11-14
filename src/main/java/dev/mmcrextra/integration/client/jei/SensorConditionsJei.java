package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.*;
import dev.mmcrextra.integration.world.*;
import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
/** Biome plus the four cached world conditions, four groups per metadata row. */
public final class SensorConditionsJei {
 public static List<String> groups(MachineRecipeDisplay recipe){
  var groups=new ArrayList<String>();if(BiomeJei.applies(recipe))groups.add("biome");
  for(var kind:WorldSensorKind.values())if(recipe.recipe().requirements().stream().anyMatch(r->r instanceof WorldConditionRequirement w&&w.kind()==kind))groups.add(kind.key());
  return List.copyOf(groups);
 }
 public static boolean applies(MachineRecipeDisplay r){return !groups(r).isEmpty();}
 public static int height(MachineRecipeDisplay r){return SensorRowLayout.height(groups(r).size());}
 public static int top(MachineRecipeDisplay r,MachineRecipeLayout l){return l.informationTextY(r)-ExtraRecipeMetadata.height(r);}
 private static SensorRowLayout.Cell cell(int i,MachineRecipeDisplay r,MachineRecipeLayout l){return SensorRowLayout.cell(i,l.durationTextX(),top(r,l),l.width()-4-l.durationTextX());}
 private static Item icon(String family){return switch(family){case "biome"->Items.GRASS_BLOCK;case "weather"->Items.WATER_BUCKET;case "dimension"->Items.ENDER_PEARL;case "moon_phase"->Items.END_STONE;default->Items.CLOCK;};}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics graphics){
  var font=Minecraft.getInstance().font;var groups=groups(r);
  for(int i=0;i<groups.size();i++){
   String family=groups.get(i);var cell=cell(i,r,l);var text=Component.translatable("jei.mmcr_extra."+family+".requirement");
   float scale=Math.min(.75f,(cell.width()-2f)/(font.lineHeight+2+font.width(text)));
   graphics.pose().pushPose();graphics.pose().translate(cell.x(),cell.y(),0);graphics.pose().scale(scale,scale,1);
   graphics.pose().pushPose();graphics.pose().scale(font.lineHeight/16f,font.lineHeight/16f,1);graphics.renderItem(icon(family).getDefaultInstance(),0,0);graphics.pose().popPose();
   graphics.drawString(font,text,font.lineHeight+2,0,0xFF404040,false);graphics.pose().popPose();
  }
 }
 public static void appendTooltip(ITooltipBuilder tooltip,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y){
  var groups=groups(r);for(int i=0;i<groups.size();i++){
   if(!cell(i,r,l).contains(x,y))continue;String family=groups.get(i);
   tooltip.add(Component.translatable("jei.mmcr_extra."+family+".description"));
   if(family.equals("biome")){for(var biome:BiomeJei.requirements(r))tooltip.add(BiomeNames.name(biome).copy().withStyle(net.minecraft.ChatFormatting.GRAY));}
   else for(var requirement:r.recipe().requirements())if(requirement instanceof WorldConditionRequirement w&&w.kind().key().equals(family)){
    if(w.kind()==WorldSensorKind.TIME)tooltip.add(Component.translatable("jei.mmcr_extra.time.range",w.minimum(),w.maximum()));
    else {var values=Component.empty();for(int j=0;j<w.values().size();j++){if(j>0)values.append(" / ");values.append(WorldSensorText.value(family,w.values().get(j)));}tooltip.add(values.withStyle(net.minecraft.ChatFormatting.GRAY));}
   }
   return;
  }
 }
}
