package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.Integrations;
import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.gui.GuiGraphics;
/** Optional recipe metadata only. Native MMCR owns duration and pagination. */
public final class ExtraRecipeMetadata {
 public static boolean spiritus(MachineRecipeDisplay r){return Integrations.has("neovitae")&&SpiritusJei.applies(r);}
 public static boolean apotheosis(MachineRecipeDisplay r){return Integrations.has("apothic_enchanting")&&ApotheosisJei.applies(r);}
 public static boolean lumen(MachineRecipeDisplay r){return Integrations.has("astralsorcery")&&LumenJei.applies(r);}
 public static boolean radiation(MachineRecipeDisplay r){return Integrations.has("nuclearcraftneohaul")&&RadiationJei.applies(r);}
 public static int emberHeight(MachineRecipeDisplay r){return Integrations.has("embers")&&EmberJei.applies(r)?10:0;}
 public static boolean applies(MachineRecipeDisplay r){return SensorConditionsJei.applies(r)||spiritus(r)||apotheosis(r)||lumen(r)||radiation(r)||emberHeight(r)>0||SoulMeteorJei.height(r)>0;}
 public static int biomeHeight(MachineRecipeDisplay r){return SensorConditionsJei.height(r);}
 public static int lumenHeight(MachineRecipeDisplay r){return lumen(r)?LumenJei.height(r):0;}
 public static int radiationHeight(MachineRecipeDisplay r){return radiation(r)?10:0;}
 public static int height(MachineRecipeDisplay r){return biomeHeight(r)+lumenHeight(r)+(spiritus(r)?SpiritusJei.HEIGHT:0)+(apotheosis(r)?ApotheosisJei.HEIGHT:0)+radiationHeight(r)+emberHeight(r)+SoulMeteorJei.height(r);}
 public static void rows(MachineRecipeDisplay r,List<Integer> rows){for(int h=0;h<biomeHeight(r);h+=10)rows.add(10);if(lumen(r))for(int h=0;h<lumenHeight(r);h+=12)rows.add(12);if(spiritus(r))rows.add(SpiritusJei.HEIGHT);for(int i=0;i<SoulMeteorJei.height(r);i+=10)rows.add(10);if(apotheosis(r))rows.add(ApotheosisJei.HEIGHT);if(radiation(r))rows.add(10);if(emberHeight(r)>0)rows.add(10);}
 public static boolean replaces(JeiDisplayEntry e){return switch(e.typeId().toString()){case "mmcr_extra:soul_energy"->Integrations.has("goety");case "mmcr_extra:meteor"->Integrations.has("neovitae");case "mmcr_extra:ember"->Integrations.has("embers");case "mmcr_extra:biome","mmcr_extra:weather","mmcr_extra:dimension","mmcr_extra:moon_phase","mmcr_extra:time"->true;case "mmcr_extra:spiritus"->Integrations.has("neovitae");case "mmcr_extra:apotheosis"->Integrations.has("apothic_enchanting");case "mmcr_extra:lumen"->Integrations.has("astralsorcery");case "mmcr_extra:radiation"->Integrations.has("nuclearcraftneohaul");default->false;};}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){if(SensorConditionsJei.applies(r))SensorConditionsJei.draw(r,l,g);if(lumen(r))LumenJei.draw(r,l,g);if(spiritus(r))SpiritusJei.draw(r,l,g);if(apotheosis(r))ApotheosisJei.draw(r,l,g);if(radiation(r))RadiationJei.draw(r,l,g);if(emberHeight(r)>0)EmberJei.draw(r,l,g);if(SoulMeteorJei.height(r)>0)SoulMeteorJei.draw(r,l,g);}
 public static void appendTooltip(ITooltipBuilder t,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y){if(SensorConditionsJei.applies(r))SensorConditionsJei.appendTooltip(t,r,l,x,y);if(lumen(r))LumenJei.appendTooltip(t,r,l,x,y);if(spiritus(r))SpiritusJei.appendTooltip(t,r,l,x,y);if(apotheosis(r))ApotheosisJei.appendTooltip(t,r,l,x,y);}
}
