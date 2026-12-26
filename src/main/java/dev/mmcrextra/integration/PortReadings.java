package dev.mmcrextra.integration;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class PortReadings {
 public static List<Component> lines(String family,String details,long amount,double radiation){
  var lines=new ArrayList<Component>();var values=details.split(";");
  switch(family){
   case "batch"->lines.add(Component.translatable("gui.mmcr_extra.batch_time",amount));
   case "spiritus","apotheosis"->{String[] keys=family.equals("spiritus")?new String[]{"raw","ruina","nihilum","invictus","vindicta"}:new String[]{"eterna","arcana","quanta"};String prefix=family.equals("spiritus")?"spiritus.neovitae.":"gui.apothic_enchanting.enchant.";for(int i=0;i<Math.min(values.length,keys.length);i++)lines.add(Component.translatable(prefix+keys[i]).append(": "+values[i]));}
   case "vis","flux"->lines.add(Component.translatable("gui.mmcr_extra.aura."+family,details));
   case "anvil_grid"->{
    if(details.equals("offline")||details.equals("overloaded"))
     lines.add(Component.translatable("gui.mmcr_extra.anvil_grid."+details));
    lines.add(Component.translatable("gui.mmcr_extra.anvil_grid.demand",amount));
   }
   case "optical_beam"->lines.addAll(dev.mmcrextra.integration.optical.OpticalText.lines(details));
   case "dragon_breath"->{
    if(details.isBlank()) lines.add(Component.translatable("gui.mmcr_extra.awaiting_dragon_breath"));
    else for(String value:values)lines.add(Component.translatable("entity.iceandfire."+value+"_dragon"));
   }
   case "weather","dimension","moon_phase","time"->lines.add(dev.mmcrextra.integration.world.WorldSensorText.reading(family,details));
   case "soul_energy"->{lines.add(Component.translatable("gui.mmcr_extra.soul_energy",amount));lines.add(Component.translatable("gui.mmcr_extra.soul_"+details));}
   case "meteor"->{lines.add(Component.translatable("gui.mmcr_extra.meteor_"+details));lines.add(Component.translatable("gui.mmcr_extra.meteor_space"));}
   case "element"->lines.add(Component.literal(details));
   case "ember"->lines.add(Component.translatable("gui.mmcr_extra.ember_stored",details));
   case "biome"->lines.add(Component.translatable("gui.mmcr_extra.biome_count",details));
   case "radiation"->lines.add(dev.mmcrextra.integration.optional.RadiationPresentation.reading(radiation));
   case "spell"->{lines.add(Component.translatable("gui.mmcr_extra."+(amount>0?"casting":"ready")));lines.add(details.isEmpty()?Component.translatable("gui.mmcr_extra.spell_recipe"):Component.translatable("spell."+details.replace(':','.')));lines.add(Component.translatable("gui.mmcr_extra.cast_remaining",String.format(Locale.ROOT,"%.1f",amount/20.0)));}
   default->{lines.add(Component.translatable("gui.mmcr_extra.buffer",amount));if(!details.isEmpty())for(String value:values)lines.add(Component.literal(value));}
  }return List.copyOf(lines);
 }
}
