package dev.mmcrextra.client;
public final class CoreRequirementJei {
 public static void register(){if(dev.mmcrextra.Integrations.has("elementalcraft"))ElementJeiAdapter.register();if(dev.mmcrextra.Integrations.has("thaumaturge"))EssentiaJeiAdapter.register();if(dev.mmcrextra.Integrations.has("irons_spellbooks"))SpellJeiAdapter.register();}
}
