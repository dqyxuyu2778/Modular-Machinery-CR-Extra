package dev.mmcrextra.integration.client.jei;

import cn.howxu.mmcr.compat.jei.*;
import cn.howxu.mmcr.compat.jei.recipe.layout.FixedRecipeLayout;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import dev.mmcrextra.integration.apotheosis.*;
import dev.mmcrextra.api.enchant.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import java.util.*;

/** Recipe metadata only: no synthetic ingredients, slots, or pattern materials. */
public final class ApotheosisJei {
 public static final int HEIGHT=34;
 private static final ApotheosisStat[] ORDER={ApotheosisStat.ETERNA,ApotheosisStat.QUANTA,ApotheosisStat.ARCANA};
 public static boolean applies(MachineRecipeDisplay recipe){return recipe.recipe().requirements().stream().anyMatch(ApotheosisRequirement.class::isInstance);}
 public static double[] range(MachineRecipeDisplay recipe,ApotheosisStat stat){double min=0,max=100;for(var requirement:recipe.recipe().requirements())if(requirement instanceof ApotheosisRequirement r&&r.stat()==stat){min=Math.max(min,r.minimum());max=Math.min(max,r.maximum());}return new double[]{min,max};}
 // Distinct legacy stats share the native three-row group. Repeated stats may belong to
 // different ports. Present those requirements separately instead of inventing an intersection.
 private static boolean groupNative(MachineRecipeDisplay display) {
  int seen = 0;
  for (var r : display.recipe().requirements()) {
   if (!(r instanceof ApotheosisRequirement a) || a.stat() == null) continue;
   int bit = 1 << a.stat().ordinal();
   if ((seen & bit) != 0) return false;
   seen |= bit;
  }
  return seen != 0;
 }
 private static int separateCount(MachineRecipeDisplay recipe, boolean group) {
  int total = 0;
  for (var r : recipe.recipe().requirements())
   if (r instanceof ApotheosisRequirement a && (!group || a.stat() == null))
    total += a.requirements().ranges().size();
  return total;
 }
 public static int height(MachineRecipeDisplay recipe) {
  boolean group = groupNative(recipe);
  return (group ? HEIGHT : 0) + separateCount(recipe, group)*EnchantStatBar.HEIGHT;
 }
 static void rows(MachineRecipeDisplay recipe, List<Integer> heights) {
  boolean group = groupNative(recipe);
  if (group) heights.add(HEIGHT);
  for (int i = separateCount(recipe, group); i > 0; i--) heights.add(EnchantStatBar.HEIGHT);
 }
 public static int top(MachineRecipeDisplay recipe,MachineRecipeLayout layout) {
  return layout.informationTextY(recipe)-height(recipe)-ExtraRecipeMetadata.radiationHeight(recipe)-ExtraRecipeMetadata.emberHeight(recipe);
 }
 public static void draw(MachineRecipeDisplay recipe,MachineRecipeLayout layout,GuiGraphics g) {
  int y = top(recipe,layout);
  boolean group = groupNative(recipe);
  if (group) {
   for(int i=0;i<ORDER.length;i++) {
    var stat = ORDER[i];
    EnchantStatBar.draw(g, stat.key(), bounds(recipe, stat), 0, y+i*10);
   }
   y += HEIGHT;
  }
  for (var r : recipe.recipe().requirements()) {
   if (!(r instanceof ApotheosisRequirement a) || (group && a.stat() != null)) continue;
   var ranges = a.requirements().ranges();
   for (var id : EnchantText.ordered(ranges.keySet())) {
    EnchantStatBar.draw(g, id, ranges.get(id), 0, y);
    y += 10;
   }
  }
 }

 private static StatRange bounds(MachineRecipeDisplay recipe, ApotheosisStat stat) {
  var values = range(recipe, stat);
  return new StatRange(values[0], values[1]);
 }
 public static List<Component> tooltip(MachineRecipeDisplay recipe, ApotheosisStat stat) {
  return EnchantStatBar.tooltip(stat.key(), bounds(recipe, stat));
 }
 public static void appendTooltip(ITooltipBuilder tooltip,MachineRecipeDisplay recipe,MachineRecipeLayout layout,double x,double y){
  if(x<4||x>166)return;
  double offset = y-top(recipe,layout);
  if (offset<0) return;
  boolean group = groupNative(recipe);
  if (group) {
   if (offset<HEIGHT) {
    int index = (int)(offset/10);
    if (index<ORDER.length) tooltip(recipe,ORDER[index]).forEach(tooltip::add);
    return;
   }
   offset-=HEIGHT;
  }
  int row = (int)(offset/10);
  for (var r : recipe.recipe().requirements()) {
   if (!(r instanceof ApotheosisRequirement a) || (group && a.stat() != null)) continue;
   var ranges = a.requirements().ranges();
   if (row<ranges.size()) {
    var id = EnchantText.ordered(ranges.keySet()).get(row);
    EnchantStatBar.tooltip(id,ranges.get(id)).forEach(tooltip::add);
    return;
   }
   row -= ranges.size();
  }
 }
 static void compact(MachineRecipeDisplay display, List<RecipeDetails.Row> rows, int available) {
  boolean group = groupNative(display);
  if (group) for (var stat : ORDER) {
   if (display.recipe().requirements().stream().noneMatch(r -> r instanceof ApotheosisRequirement a && a.stat() == stat)) continue;
   StatRange range = bounds(display, stat);
   rows.add(new RecipeDetails.Row(stat.displayName(), null, tooltip(display, stat),
           (g, x, y, width) -> EnchantStatBar.fit(g, stat.key(), range, x, y, width)));
  }
  int count = separateCount(display, group);
  if (count == 0) return;
  // FixedRecipePage copies tooltip lines when the layout opens. Never freeze a timed page there.
  boolean grouped = count > INLINE_LIMIT;
  int visible = grouped ? Math.max(0,available-rows.size()-1) : count;
  for (var r : display.recipe().requirements()) {
   if (visible == 0) break;
   if (!(r instanceof ApotheosisRequirement a) || (group && a.stat() != null)) continue;
   var ranges = a.requirements().ranges();
   for (var id : EnchantText.ordered(ranges.keySet())) {
    var range = ranges.get(id);
    var title = EnchantText.onPanel(EnchantText.name(id));
    rows.add(new RecipeDetails.Row(title, null, EnchantStatBar.tooltip(id, range),
            (g, x, y, width) -> EnchantStatBar.fit(g, id, range, x, y, width)));
    if (--visible == 0) break;
   }
  }
  if (grouped) {
   // Occupy the last visible row even when other metadata has already filled the preset.
   var title = Component.translatable("gui.mmcr_extra.enchant.requirements").append(" ×"+count);
   rows.add(new RecipeDetails.Row(title,null,List.of()));
  }
 }
 private static final int INLINE_LIMIT = 6;
 private static List<Component> compactLabels(MachineRecipeDisplay display, int limit, boolean group) {
  var labels = new ArrayList<Component>(limit);
  if (limit == 0) return labels;
  for (var r : display.recipe().requirements()) {
   if (!(r instanceof ApotheosisRequirement a) || (group && a.stat() != null)) continue;
   var ranges = a.requirements().ranges();
   for (var id : EnchantText.ordered(ranges.keySet())) {
    labels.add(EnchantText.required(id,ranges.get(id)));
    if (labels.size() == limit) return labels;
   }
  }
  return labels;
 }
 static void compactExtras(IRecipeExtrasBuilder builder, MachineRecipeDisplay display, FixedRecipeLayout fixed) {
  boolean group = groupNative(display);
  int count = separateCount(display, group);
  if (count > INLINE_LIMIT) CompactEnchantTooltip.attach(builder, fixed, compactLabels(display,count,group));
 }
}
