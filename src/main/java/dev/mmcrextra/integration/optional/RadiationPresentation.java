package dev.mmcrextra.integration.optional;
import com.nred.nuclearcraft.radiation.RadiationHelper;
import net.minecraft.network.chat.Component;
/** Keep NuclearCraft's unit prefixes/configuration and dose colour thresholds. */
public final class RadiationPresentation {
 public static Component value(double radiation){return Component.literal(RadiationHelper.radsPrefix(radiation,false)).withStyle(RadiationHelper.getRadiationTextColor(radiation));}
 public static Component reading(double radiation){return Component.translatable("gui.mmcr_extra.radiation",value(radiation));}
 public static Component range(double min,double max){
  if(max==Double.MAX_VALUE)return Component.translatable("jei.mmcr_extra.condition.radiation_min",value(min));
  if(min<=0)return Component.translatable("jei.mmcr_extra.condition.radiation_max",value(max));
  return Component.translatable("jei.mmcr_extra.condition.radiation_range",value(min),value(max));
 }
}
