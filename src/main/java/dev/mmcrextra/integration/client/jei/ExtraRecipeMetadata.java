package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import cn.howxu.mmcr.compat.jei.recipe.layout.FixedRecipeLayout;
import dev.mmcrextra.Integrations;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import dev.mmcrextra.integration.optional.RadiationPresentation;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.lang.ref.WeakReference;
import cn.howxu.mmcr.api.recipe.MachineRecipeCatalog;
import cn.howxu.mmcr.api.recipe.RecipeRegistry;
import dev.mmcrextra.integration.apotheosis.ApotheosisRequirement;
import net.minecraft.resources.ResourceLocation;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import net.minecraft.client.gui.GuiGraphics;
/** Optional recipe metadata only. Native MMCR owns duration and pagination. */
public final class ExtraRecipeMetadata implements RecipeDetails {
 @Override public int order() { return 60; }

 // A JEI category has one size for every recipe in its pool. Inspect a pool only when
 // the stock BIG canvas cannot fit, and only once per immutable MMCR catalogue.
 private record Measurement(WeakReference<MachineRecipeCatalog> catalog, boolean extended) {}
 private static final Map<ResourceLocation, Measurement> measurements =
         Collections.synchronizedMap(new WeakHashMap<>());

 public static int fitIndustrialHeight(ResourceLocation pool, int requested) {
  if (pool == null || requested <= 110) return requested;
  var mc = net.minecraft.client.Minecraft.getInstance();
  if (mc == null || mc.getWindow() == null) return requested;
  int fitted = industrialHeight(requested, mc.getWindow().getGuiScaledHeight());
  if (fitted == requested || FixedRecipeLayout.forPool(pool) != null || !Integrations.has("apothic_enchanting")) return requested;
  var catalog = RecipeRegistry.catalogForPool(pool);
  if (catalog == null || catalog.recipes().isEmpty()) return requested;
  var last = measurements.get(pool);
  if (last == null || last.catalog().get() != catalog) {
   last = new Measurement(new WeakReference<>(catalog), hasIndustrialRequirements(catalog));
   measurements.put(pool, last);
  }
  return last.extended() ? fitted : requested;
 }

 static int industrialHeight(int requested, int scaledHeight) {
  // Reserve JEI tabs, title, navigation, borders and room for a centered search bar.
  return Math.min(requested, Math.max(116, scaledHeight - 124));
 }

 private static boolean hasIndustrialRequirements(MachineRecipeCatalog catalog) {
  for (var recipe : catalog.recipes())
   for (var requirement : recipe.requirements())
    if (requirement instanceof ApotheosisRequirement a && a.stat() == null) return true;
  return false;
 }

 // 0.2.6 calls this provider before it falls back to an ingredient slot.
 @Override public boolean handles(MachineRequirement requirement) {
  var id = requirement.type().id();
  if (!id.getNamespace().equals("mmcr_extra")) return false;
  return switch (id.getPath()) {
   case "vis", "flux", "anvil_grid", "optical_beam", "dragon_breath", "biome", "weather", "dimension", "moon_phase", "time" -> true;
   case "soul_energy" -> Integrations.has("goety");
   case "meteor", "spiritus" -> Integrations.has("neovitae");
   case "ember" -> Integrations.has("embers");
   case "apotheosis" -> Integrations.has("apothic_enchanting");
   case "lumen" -> Integrations.has("astralsorcery");
   case "radiation" -> Integrations.has("nuclearcraftneohaul");
   default -> false;
  };
 }

 @Override public void append(MachineRecipeDisplay r, List<Row> rows) {
  // BIG retains the individually hoverable, variable-height native mod gauges.
  if (r.recipe().runtimeRequirements().stream().noneMatch(this::handles)) return;
  var fixed = FixedRecipeLayout.forPool(r.recipePoolId());
  var aura = AuraJei.row(r.recipe().requirements());
  if (fixed == null) {
   if (aura != null) rows.add(aura);
   return;
  }
  List<Row> extra = new ArrayList<>();
  if (aura != null) extra.add(aura);
  SensorConditionsJei.compact(r, extra);
  if (lumen(r)) LumenJei.compact(r, extra);
  if (spiritus(r)) SpiritusJei.compact(r, extra);
  for (Component label : SoulMeteorJei.lines(r)) extra.add(text(label));
  if (apotheosis(r)) ApotheosisJei.compact(r, extra, fixed.textRows() - 1 - rows.size());
  if (radiation(r)) {
   var bounds = RadiationJei.range(r);
   extra.add(text(RadiationPresentation.range(bounds[0], bounds[1])));
  }
  if (emberHeight(r) != 0) extra.add(text(Component.translatable("jei.mmcr_extra.ember", EmberJei.amount(r))));
  // FixedRecipePage reserves row zero for duration and clips overflow without a pager.
  int free = fixed.textRows() - 1 - rows.size();
  if (extra.size() <= free) { rows.addAll(extra); return; }
  if (extra.isEmpty()) return;
  if (free <= 0) {
   int i = fixed.textRows() - 2;
   Row last = rows.get(i);
   rows.set(i, overflow(last, extra));
  } else {
   rows.addAll(extra.subList(0, free - 1));
   rows.add(overflow(extra.get(free - 1), extra.subList(free, extra.size())));
  }
 }
 public static void compactExtras(IRecipeExtrasBuilder builder, MachineRecipeDisplay display) {
  var fixed = FixedRecipeLayout.forPool(display.recipePoolId());
  if (fixed != null && apotheosis(display)) ApotheosisJei.compactExtras(builder, display, fixed);
 }

 private static Row text(Component label) { return new Row(label, null, List.of(label)); }
 private static Row overflow(Row first, List<Row> rest) {
  var info = new ArrayList<>(first.tooltip());
  for (Row row : rest) info.addAll(row.tooltip().isEmpty() ? List.of(row.label()) : row.tooltip());
  if (first.renderer() instanceof AuraJei.Bars)
   return new Row(first.label(), first.icon(), info, first.renderer());
  return new Row(Component.literal("+" + rest.size() + "  ").append(first.label()), first.icon(), info);
 }

 public static boolean spiritus(MachineRecipeDisplay r){return Integrations.has("neovitae")&&SpiritusJei.applies(r);}
 public static boolean apotheosis(MachineRecipeDisplay r){return Integrations.has("apothic_enchanting")&&ApotheosisJei.applies(r);}
 public static boolean lumen(MachineRecipeDisplay r){return Integrations.has("astralsorcery")&&LumenJei.applies(r);}
 public static boolean radiation(MachineRecipeDisplay r){return Integrations.has("nuclearcraftneohaul")&&RadiationJei.applies(r);}
 public static int emberHeight(MachineRecipeDisplay r){return Integrations.has("embers")&&EmberJei.applies(r)?10:0;}
 public static boolean applies(MachineRecipeDisplay r){return SensorConditionsJei.applies(r)||spiritus(r)||apotheosis(r)||lumen(r)||radiation(r)||emberHeight(r)>0||SoulMeteorJei.height(r)>0;}
 public static int biomeHeight(MachineRecipeDisplay r){return SensorConditionsJei.height(r);}
 public static int lumenHeight(MachineRecipeDisplay r){return Integrations.has("astralsorcery") ? LumenJei.height(r) : 0;}
 public static int radiationHeight(MachineRecipeDisplay r){return radiation(r)?10:0;}
 public static int height(MachineRecipeDisplay r){return biomeHeight(r)+lumenHeight(r)+(spiritus(r)?SpiritusJei.HEIGHT:0)+(apotheosis(r)?ApotheosisJei.height(r):0)+radiationHeight(r)+emberHeight(r)+SoulMeteorJei.height(r);}
 public static void rows(MachineRecipeDisplay r, List<Integer> rows) {
  int sensors = biomeHeight(r);
  for (int h = 0; h < sensors; h += 10) rows.add(10);
  int lumen = lumenHeight(r);
  for (int h = 0; h < lumen; h += 12) rows.add(12);
  if (spiritus(r)) rows.add(SpiritusJei.HEIGHT);
  int labels = SoulMeteorJei.height(r);
  for (int h = 0; h < labels; h += 10) rows.add(10);
  if (apotheosis(r)) ApotheosisJei.rows(r, rows);
  if (radiation(r)) rows.add(10);
  if (emberHeight(r) > 0) rows.add(10);
 }
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){SensorConditionsJei.draw(r,l,g);if(lumen(r))LumenJei.draw(r,l,g);if(spiritus(r))SpiritusJei.draw(r,l,g);if(apotheosis(r))ApotheosisJei.draw(r,l,g);if(radiation(r))RadiationJei.draw(r,l,g);if(emberHeight(r)>0)EmberJei.draw(r,l,g);if(SoulMeteorJei.height(r)>0)SoulMeteorJei.draw(r,l,g);}
 public static void appendTooltip(ITooltipBuilder t,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y){SensorConditionsJei.appendTooltip(t,r,l,x,y);if(lumen(r))LumenJei.appendTooltip(t,r,l,x,y);if(spiritus(r))SpiritusJei.appendTooltip(t,r,l,x,y);if(apotheosis(r))ApotheosisJei.appendTooltip(t,r,l,x,y);}
}
