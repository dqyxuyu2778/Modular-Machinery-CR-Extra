package dev.mmcrextra.integration.apotheosis;
import net.minecraft.util.StringRepresentable;
import net.minecraft.network.chat.Component;
import com.mojang.serialization.Codec;
public enum ApotheosisStat implements StringRepresentable {
 ETERNA("eterna","draconic_endshelf"), ARCANA("arcana","heart_seashelf"), QUANTA("quanta","beeshelf");
 public static final Codec<ApotheosisStat> CODEC=StringRepresentable.fromEnum(ApotheosisStat::values);
 private final String id,icon;
 ApotheosisStat(String id,String icon){this.id=id;this.icon=icon;}
 public String getSerializedName(){return id;}
 public String icon(){return icon;}
 public net.minecraft.resources.ResourceLocation key(){
  return switch(this) {
   case ETERNA -> dev.mmcrextra.api.enchant.IndustrialEnchanting.ETERNA;
   case ARCANA -> dev.mmcrextra.api.enchant.IndustrialEnchanting.ARCANA;
   case QUANTA -> dev.mmcrextra.api.enchant.IndustrialEnchanting.QUANTA;
  };
 }
 public Component displayName(){return Component.translatable("gui.apothic_enchanting.enchant."+id);}
 public static String format(double value){return String.format(java.util.Locale.ROOT,"%.1f",value);}
}
