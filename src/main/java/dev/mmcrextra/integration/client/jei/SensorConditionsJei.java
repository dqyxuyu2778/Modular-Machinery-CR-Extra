package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.*;
import dev.mmcrextra.integration.world.*;
import java.util.*;
import dev.mmcrextra.integration.dragon.DragonBreathRequirement;
import dev.mmcrextra.integration.optical.OpticalRequirement;
import dev.mmcrextra.integration.anvil.GridRequirement;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
/** Biome, cached world conditions and physical breath contact, four groups per metadata row. */
public final class SensorConditionsJei {
 private static int mask(MachineRecipeDisplay recipe){
  int active = 0;
  for (var condition : recipe.recipe().requirements()) {
   if (condition instanceof CoreRequirement core && core.kind().getPath().equals("biome")) active |= 1;
   else if (condition instanceof GridRequirement) active |= 1 << 18;
   else if (condition instanceof OpticalRequirement) active |= 1 << 17;
   else if (condition instanceof DragonBreathRequirement) active |= (1 << 16);
   else if (condition instanceof WorldConditionRequirement world) active |= 2 << world.kind().ordinal();
  }
  return active;
 }
 public static List<String> groups(MachineRecipeDisplay recipe){
  int active = mask(recipe);
  if (active == 0) return List.of();
  var groups = new ArrayList<String>(Integer.bitCount(active));
  if ((active & 1) != 0) groups.add("biome");
  for (var k : WorldSensorKind.values()) if ((active & (2 << k.ordinal())) != 0) groups.add(k.key());
  if ((active & (1 << 16)) != 0) groups.add("dragon_breath");
  if ((active & (1 << 17)) != 0) groups.add("optical_beam");
  if ((active & (1 << 18)) != 0) groups.add("anvil_grid");
  return groups;
 }
 public static boolean applies(MachineRecipeDisplay r){return mask(r) != 0;}
 public static int height(MachineRecipeDisplay r){return SensorRowLayout.height(Integer.bitCount(mask(r)));}
 public static int top(MachineRecipeDisplay r,MachineRecipeLayout l){return l.informationTextY(r)-ExtraRecipeMetadata.height(r);}
 private static SensorRowLayout.Cell cell(int i, int count, int y, MachineRecipeLayout layout) {
  return SensorRowLayout.cell(i, count, layout.durationTextX(), y, layout.width()-4-layout.durationTextX());
 }
 private static Item icon(String family){return switch(family){case "anvil_grid"->dev.mmcrextra.MissionContent.PORT_ITEMS.get(CorePortKind.ANVIL_GRID_INPUT).get();case "optical_beam"->dev.mmcrextra.MissionContent.PORT_ITEMS.get(CorePortKind.OPTICAL_BEAM_INPUT).get();case "dragon_breath"->dev.mmcrextra.MissionContent.PORT_ITEMS.get(CorePortKind.DRAGON_BREATH_INPUT).get();case "biome"->Items.GRASS_BLOCK;case "weather"->Items.WATER_BUCKET;case "dimension"->Items.ENDER_PEARL;case "moon_phase"->Items.END_STONE;default->Items.CLOCK;};}

 public static void draw(MachineRecipeDisplay r, MachineRecipeLayout l, GuiGraphics graphics) {
  var groups = groups(r);
  if (groups.isEmpty()) return;
  var font = Minecraft.getInstance().font;
  int top = top(r, l);
  for (int i=0; i<groups.size(); i++) {
   String family = groups.get(i);
   var cell = cell(i,groups.size(),top,l);
   var text = Component.translatable("jei.mmcr_extra."+family+".requirement");
   int iconWidth = font.lineHeight + 2;
   float scale = Math.min(.75f, (cell.width()-2f) / (iconWidth + font.width(text)));
   // A one- or two-column row can usually show the selected value as well as the label.
   // Do not shrink text further or imply the first of several values is the only one.
   if ((cell.width()-2f) / scale - iconWidth - font.width(text) > 15) {
    var info = details(r, family);
    if (info.size() > 1) {
     var extra = Component.literal("  ").append(info.get(1).copy().withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
     if (info.size() > 2) extra.append(" …");
     if ((iconWidth + font.width(text) + font.width(extra)) * scale <= cell.width()-2)
      text.append(extra);
    }
   }
   var pose = graphics.pose();
   pose.pushPose();
   pose.translate(cell.x(), cell.y(), 0);
   pose.scale(scale,scale,1);
   pose.pushPose();
   pose.scale(font.lineHeight/16f,font.lineHeight/16f,1);
   graphics.renderItem(icon(family).getDefaultInstance(),0,0);
   pose.popPose();
   graphics.drawString(font,text,iconWidth,0,0xFF404040,false);
   pose.popPose();
  }
 }
 public static void appendTooltip(ITooltipBuilder tooltip,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y) {
  var groups=groups(r);
  if (groups.isEmpty()) return;
  int top=top(r,l);
  for(int i=0;i<groups.size();i++) {
   if (cell(i,groups.size(),top,l).contains(x,y)) {
    tooltip.addAll(details(r,groups.get(i)));
    return;
   }
  }
 }
 static void compact(MachineRecipeDisplay r, List<RecipeDetails.Row> rows) {
  for (String family : groups(r)) {
   var info = details(r, family);
   var text = Component.translatable("jei.mmcr_extra." + family + ".requirement");
   if (info.size() > 1) text.append("  ").append(info.get(1).copy().withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
   if (info.size() > 2) text.append(" …");
   rows.add(new RecipeDetails.Row(text, net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(icon(family)), info));
  }
 }
 private static List<Component> details(MachineRecipeDisplay r, String family) {
   var tooltip = new ArrayList<Component>();
   tooltip.add(Component.translatable("jei.mmcr_extra."+family+".description"));
   if(family.equals("biome")){for(var biome:BiomeJei.requirements(r))tooltip.add(BiomeNames.name(biome).copy().withStyle(net.minecraft.ChatFormatting.GRAY));}
   else if(family.equals("anvil_grid")){
    long kw = r.recipe().requirements().stream().filter(GridRequirement.class::isInstance)
        .map(GridRequirement.class::cast).mapToLong(GridRequirement::kw).sum();
    tooltip.add(Component.literal(kw + " kW").withStyle(net.minecraft.ChatFormatting.GRAY));
   }
   else if(family.equals("optical_beam")){
    for(var req:r.recipe().requirements()) if(req instanceof OpticalRequirement beam)
     dev.mmcrextra.integration.optical.OpticalText.preview(tooltip,beam);
   }
   else if(family.equals("dragon_breath")){
    for(var req:r.recipe().requirements()) if(req instanceof DragonBreathRequirement b)
      tooltip.add(Component.translatable("entity.iceandfire."+b.dragon()+"_dragon").withStyle(net.minecraft.ChatFormatting.GRAY));
   }
   else for(var requirement:r.recipe().requirements())if(requirement instanceof WorldConditionRequirement w&&w.kind().key().equals(family)){
    if(w.kind()==WorldSensorKind.TIME)tooltip.add(Component.translatable("jei.mmcr_extra.time.range",w.minimum(),w.maximum()));
    else {var values=Component.empty();for(int j=0;j<w.values().size();j++){if(j>0)values.append(" / ");values.append(WorldSensorText.value(family,w.values().get(j)));}tooltip.add(values.withStyle(net.minecraft.ChatFormatting.GRAY));}
   }
   return List.copyOf(tooltip);
 }
}
