package dev.mmcrextra.integration.me;
import appeng.api.stacks.AEKey;
import dev.mmcrextra.Integrations;
import net.minecraft.resources.ResourceLocation;
public final class ResourceKeys {
 public static AEKey key(String family,ResourceLocation id){return switch(family){
  case "essentia"->Integrations.has("thaumicenergistics_ce")?EssentiaKeys.key(id):null;
  case "lumen"->Integrations.has("appliedas")?LumenKeys.key(id):null;
  default->null;};}
 public static boolean matches(String family,AEKey key){return key!=null&&switch(family){case "essentia"->Integrations.has("thaumicenergistics_ce")&&EssentiaKeys.matches(key);case "lumen"->Integrations.has("appliedas")&&LumenKeys.matches(key);default->false;};}
 public static boolean supported(AEKey key){return matches("essentia",key)||matches("lumen",key);}
}
