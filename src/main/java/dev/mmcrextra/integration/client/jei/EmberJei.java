package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.CoreRequirement;
import dev.mmcrextra.MMCRExtra;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
public final class EmberJei {
 public static long amount(MachineRecipeDisplay r){return r.recipe().requirements().stream().filter(CoreRequirement.class::isInstance).map(CoreRequirement.class::cast).filter(c->c.kind().equals(MMCRExtra.extraId("ember"))).mapToLong(CoreRequirement::amount).sum();}
 public static boolean applies(MachineRecipeDisplay r){return amount(r)>0;}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){g.pose().pushPose();g.pose().translate(4,l.informationTextY(r)-9,0);g.pose().scale(.75f,.75f,1);g.drawString(Minecraft.getInstance().font,Component.translatable("jei.mmcr_extra.ember",amount(r)),0,0,0x404040,false);g.pose().popPose();}
}
