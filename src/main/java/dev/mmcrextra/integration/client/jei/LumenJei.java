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
 public static List<CoreRequirement> requirements(MachineRecipeDisplay r){return r.recipe().requirements().stream().filter(CoreRequirement.class::isInstance).map(CoreRequirement.class::cast).filter(v->v.kind().getPath().equals("lumen")).toList();}
 public static boolean applies(MachineRecipeDisplay r){return !requirements(r).isEmpty();}
 public static int height(MachineRecipeDisplay r){return ((requirements(r).size()+2)/3)*12;}
 public static int top(MachineRecipeDisplay r,MachineRecipeLayout l){return l.informationTextY(r)-ExtraRecipeMetadata.height(r)+ExtraRecipeMetadata.biomeHeight(r);}
 public static LumenStack stack(CoreRequirement r){return LumenStack.of(RegistriesAS.REGISTRY_LUMEN.get(r.key()),(int)r.amount());}
 public static LumenIngredientRenderer renderer(CoreRequirement r){return new LumenIngredientRenderer(LumenIngredientRenderer.Display.SHORT_BAR,LumenIngredientRenderer.TooltipMode.SHOW_AMOUNT,(int)r.amount());}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){var reqs=requirements(r);for(int i=0;i<reqs.size();i++)renderer(reqs.get(i)).render(g,stack(reqs.get(i)),4+54*(i%3),top(r,l)+12*(i/3)+2);}
 public static void appendTooltip(ITooltipBuilder t,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y){var reqs=requirements(r);for(int i=0;i<reqs.size();i++){int left=4+54*(i%3),top=top(r,l)+12*(i/3)+2;var renderer=renderer(reqs.get(i));if(x>=left&&x<left+renderer.getWidth()&&y>=top&&y<top+renderer.getHeight())renderer.getTooltip(stack(reqs.get(i)),TooltipFlag.Default.NORMAL).forEach(t::add);}}
}
