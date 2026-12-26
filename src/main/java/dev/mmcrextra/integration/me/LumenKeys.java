package dev.mmcrextra.integration.me;
public final class LumenKeys {
 public static appeng.api.stacks.AEKey key(net.minecraft.resources.ResourceLocation id){var type=hellfirepvp.astralsorcery.common.lib.RegistriesAS.REGISTRY_LUMEN.get(id);return type==null?null:com.appliedastralsorcery.lumen.LumenKey.of(type);}
 public static boolean matches(appeng.api.stacks.AEKey key){return key instanceof com.appliedastralsorcery.lumen.LumenKey;}

 public static boolean owns(appeng.api.stacks.AEKeyType type) {
    return type == com.appliedastralsorcery.lumen.LumenKeyType.INSTANCE;
 }
}
