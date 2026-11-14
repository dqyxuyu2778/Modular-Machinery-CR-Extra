package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.CoreRequirement;
import dev.mmcrextra.integration.optional.RadiationPresentation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
/** A native-sized metadata text row, not a JEI ingredient or an AE material. */
public final class RadiationJei {
 public static boolean applies(MachineRecipeDisplay r){return r.recipe().requirements().stream().anyMatch(v->v instanceof CoreRequirement c&&c.kind().getPath().equals("radiation"));}
 public static double[] range(MachineRecipeDisplay r){double min=0,max=Double.MAX_VALUE;for(var v:r.recipe().requirements())if(v instanceof CoreRequirement c&&c.kind().getPath().equals("radiation")){min=Math.max(min,c.minimum());max=Math.min(max,c.maximum());}return new double[]{min,max};}
 public static int top(MachineRecipeDisplay r,MachineRecipeLayout l){return l.informationTextY(r)-10-ExtraRecipeMetadata.emberHeight(r);}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){var bounds=range(r);g.pose().pushPose();g.pose().translate(4,top(r,l)+1,0);g.pose().scale(.75f,.75f,1);g.drawString(Minecraft.getInstance().font,RadiationPresentation.range(bounds[0],bounds[1]),0,0,0x404040,false);g.pose().popPose();}
}
