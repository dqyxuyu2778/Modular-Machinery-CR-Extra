package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.*;
import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
/** MMCR metadata typography and icon geometry; no JEI ingredient registration. */
public final class BiomeJei {
 public static List<ResourceLocation> requirements(MachineRecipeDisplay r){return r.recipe().requirements().stream().filter(CoreRequirement.class::isInstance).map(CoreRequirement.class::cast).filter(v->v.kind().getPath().equals("biome")).map(CoreRequirement::key).distinct().toList();}
 public static boolean applies(MachineRecipeDisplay r){return !requirements(r).isEmpty();}
 public static int top(MachineRecipeDisplay r,MachineRecipeLayout l){return l.informationTextY(r)-ExtraRecipeMetadata.height(r);}
 public static void draw(MachineRecipeDisplay r,MachineRecipeLayout l,GuiGraphics g){
  var font=Minecraft.getInstance().font;float textScale=.75f;
  g.pose().pushPose();g.pose().scale(textScale,textScale,1);
  int x=(int)(l.durationTextX()/textScale),y=(int)(top(r,l)/textScale);
  g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(font.lineHeight/16f,font.lineHeight/16f,1);g.renderItem(Items.GRASS_BLOCK.getDefaultInstance(),0,0);g.pose().popPose();
  g.drawString(font,Component.translatable("jei.mmcr_extra.biome.requirement"),x+font.lineHeight+2,y,0xFF404040,false);g.pose().popPose();
 }
 public static void appendTooltip(ITooltipBuilder t,MachineRecipeDisplay r,MachineRecipeLayout l,double x,double y){
  if(x<l.durationTextX()||x>=l.width()-4||y<top(r,l)||y>=top(r,l)+10)return;
  t.add(Component.translatable("jei.mmcr_extra.biome.description"));
  for(var biome:requirements(r))t.add(BiomeNames.name(biome).copy().withStyle(net.minecraft.ChatFormatting.GRAY));
 }
}
