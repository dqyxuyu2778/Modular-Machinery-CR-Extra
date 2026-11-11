package dev.mmcrextra.integration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
public final class BiomeNames {
 private BiomeNames() {}
 public static Component name(ResourceLocation biome){
  String fallback=java.util.Arrays.stream(biome.getPath().replace('/', '_').split("_")).map(w->w.isEmpty()?w:Character.toUpperCase(w.charAt(0))+w.substring(1)).collect(java.util.stream.Collectors.joining(" "));
  return Component.translatableWithFallback("biome."+biome.getNamespace()+"."+biome.getPath().replace('/','.'),fallback);
 }
}
