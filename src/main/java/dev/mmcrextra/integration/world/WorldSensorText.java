package dev.mmcrextra.integration.world;
import net.minecraft.network.chat.Component;
public final class WorldSensorText {
 public static Component value(String family,String value){return switch(family){
  case "weather"->Component.translatable("gui.mmcr_extra.weather."+value);
  case "moon_phase"->Component.translatable("gui.mmcr_extra.moon_phase."+value);
  case "time"->Component.literal(value+" tick");
  default->Component.literal(value);
 };}
 public static Component reading(String family,String value){return value.isEmpty()?Component.translatable("gui.mmcr_extra.sensor.pending"):Component.translatable("gui.mmcr_extra.sensor."+family,value(family,value));}
}
