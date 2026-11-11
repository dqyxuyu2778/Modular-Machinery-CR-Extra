package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.Integrations;
import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.gui.GuiGraphics;
/** Only declared optional conditions reserve space. Native MMCR handles paging and duration. */
public final class ExtraRecipeMetadata {
 public static boolean spiritus(MachineRecipeDisplay r){return Integrations.has("neovitae")&&SpiritusJei.applies(r);}
 public static boolean apotheosis(MachineRecipeDisplay r){return Integrations.has("apothic_enchanting")&&ApotheosisJei.applies(r);}
 public static boolean applies(MachineRecipeDisplay r){return spiritus(r)||apotheosis(r);}
 public static int height(MachineRecipeDisplay r){return (spiritus(r)?SpiritusJei.HEIGHT:0)+(apotheosis(r)?ApotheosisJei.HEIGHT:0);}
 public static void rows(MachineRecipeDisplay r,List<Integer> rows){if(spiritus(r))rows.add(SpiritusJei.HEIGHT);if(apotheosis(r))rows.add(ApotheosisJei.HEIGHT);}
 public static boolean replaces(JeiDisplayEntry e){return (Integrations.has("neovitae")&&e.typeId().toString().equals("eotp_core:spiritus"))||(Integrations.has("apothic_enchanting")&&e.typeId().toString().equals("eotp_core:apotheosis"));}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){if(spiritus(r))SpiritusJei.draw(r,l,g);if(apotheosis(r))ApotheosisJei.draw(r,l,g);}
 public static void appendTooltip(ITooltipBuilder t,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y){if(spiritus(r))SpiritusJei.appendTooltip(t,r,l,x,y);if(apotheosis(r))ApotheosisJei.appendTooltip(t,r,l,x,y);}
}
