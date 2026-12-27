package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.CoreRequirement;
import hellfirepvp.astralsorcery.common.integration.jei.ingredient.LumenIngredientRenderer;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.lumen.LumenStack;
import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.TooltipFlag;
/** The exact short-bar renderer, capacity and hover mode used by Astral Sorcery's altar JEI. */
public final class LumenJei {
 private static boolean isLumen(CoreRequirement value) { return value.kind().getPath().equals("lumen"); }
 public static List<CoreRequirement> requirements(MachineRecipeDisplay r) {
  return r.recipe().requirements().stream().filter(CoreRequirement.class::isInstance)
   .map(CoreRequirement.class::cast).filter(LumenJei::isLumen).toList();
 }
 public static boolean applies(MachineRecipeDisplay r) {
  for (var requirement : r.recipe().requirements())
   if (requirement instanceof CoreRequirement core && isLumen(core)) return true;
  return false;
 }
 public static int height(MachineRecipeDisplay r) {
  int count = 0;
  for (var requirement : r.recipe().requirements())
   if (requirement instanceof CoreRequirement core && isLumen(core)) count++;
  return ((count + 2) / 3) * 12;
 }
 public static int top(MachineRecipeDisplay r,MachineRecipeLayout l){return l.informationTextY(r)-ExtraRecipeMetadata.height(r)+ExtraRecipeMetadata.biomeHeight(r);}
 public static LumenStack stack(CoreRequirement r){return LumenStack.of(RegistriesAS.REGISTRY_LUMEN.get(r.key()),(int)r.amount());}
 public static LumenIngredientRenderer renderer(CoreRequirement r){return new LumenIngredientRenderer(LumenIngredientRenderer.Display.SHORT_BAR,LumenIngredientRenderer.TooltipMode.SHOW_AMOUNT,(int)r.amount());}
 public static void draw(MachineRecipeDisplay r, MachineRecipeLayout l, GuiGraphics g) {
  var reqs = requirements(r);
  if (reqs.isEmpty()) return;
  int base = top(r, l) + 2;
  for (int i = 0; i < reqs.size(); i++) {
   var req = reqs.get(i);
   renderer(req).render(g, stack(req), 4 + 54 * (i % 3), base + 12 * (i / 3));
  }
 }
 public static void appendTooltip(ITooltipBuilder t, MachineRecipeDisplay r, MachineRecipeLayout l, double x, double y) {
  var reqs = requirements(r);
  if (reqs.isEmpty()) return;
  int base = top(r, l) + 2;
  for (int i = 0; i < reqs.size(); i++) {
   int left = 4 + 54 * (i % 3), top = base + 12 * (i / 3);
   if (x < left || y < top) continue;
   var renderer = renderer(reqs.get(i));
   if (x < left + renderer.getWidth() && y < top + renderer.getHeight())
    renderer.getTooltip(stack(reqs.get(i)), TooltipFlag.Default.NORMAL).forEach(t::add);
  }
 }
 static void compact(MachineRecipeDisplay display, java.util.List<RecipeDetails.Row> rows) {
  for (var req : requirements(display)) {
   var bar = renderer(req);
   var value = stack(req);
   var tooltip = bar.getTooltip(value, TooltipFlag.Default.NORMAL);
   var label = tooltip.isEmpty() ? net.minecraft.network.chat.Component.literal(req.key().toString()) : tooltip.getFirst();
   rows.add(new RecipeDetails.Row(label, null, tooltip, (g, x, y, width) -> {
    bar.render(g, value, x, y);
    var font = net.minecraft.client.Minecraft.getInstance().font;
    if (bar.getWidth() + font.width(label) + 4 <= width)
     g.drawString(font, label, x + bar.getWidth() + 4, y, 0xff403e53, false);
   }));
  }
 }
}
