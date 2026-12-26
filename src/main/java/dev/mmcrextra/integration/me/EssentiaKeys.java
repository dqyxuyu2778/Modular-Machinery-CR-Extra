package dev.mmcrextra.integration.me;
public final class EssentiaKeys {
 public static appeng.api.stacks.AEKey key(net.minecraft.resources.ResourceLocation id){return thaumicenergistics_ce.integration.ae2.AEssentiaKey.of(id);}
 public static boolean matches(appeng.api.stacks.AEKey key){return key instanceof thaumicenergistics_ce.integration.ae2.AEssentiaKey;}

 public static boolean owns(appeng.api.stacks.AEKeyType type) {
    return type == thaumicenergistics_ce.integration.ae2.AEssentiaKeyType.INSTANCE;
 }
}
