package dev.mmcrextra;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.registries.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
@Mod(MMCRExtra.MOD_ID)
public final class MMCRExtra {
 public static final String MOD_ID="mmcr_extra";
 public static ResourceLocation extraId(String path){return ResourceLocation.fromNamespaceAndPath(MOD_ID,path);}
 public static final DeferredRegister.Items EXTRA_ITEMS=DeferredRegister.createItems(MOD_ID);
 public static final DeferredRegister.Blocks EXTRA_BLOCKS=DeferredRegister.createBlocks(MOD_ID);
 public static final DeferredRegister<BlockEntityType<?>> EXTRA_ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,MOD_ID);
 // Test release: all Extra-owned registrations use mmcr_extra; no legacy remapping.
 public static final String CONTENT_NAMESPACE="mmcr_extra";
 public static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(CONTENT_NAMESPACE,path);}
 public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(CONTENT_NAMESPACE);
 public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(CONTENT_NAMESPACE);
 public static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,CONTENT_NAMESPACE);
 public static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,MOD_ID);
 public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,MOD_ID);
 public MMCRExtra(IEventBus bus){
  MissionContent.register(bus);
  if (Integrations.has("apothic_enchanting")) {
   dev.mmcrextra.api.enchant.IndustrialEnchanting.register(bus);
   if (Integrations.has("create", "create_dragons_plus", "create_enchantment_industry"))
    dev.mmcrextra.integration.cei.InfusionEnvironment.register(bus);
  }
  net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.OnDatapackSyncEvent event) -> {
   if (event.getPlayer() == null) dev.mmcrextra.integration.CorePortEntity.invalidateReadings();
  });
  if(Integrations.has("ae2"))dev.mmcrextra.pattern.PatternExpansion.register(bus);
  TABS.register("main",()->CreativeModeTab.builder().title(Component.translatable("itemGroup.mmcr_extra")).icon(()->MissionContent.PORT_ITEMS.get(dev.mmcrextra.integration.CorePortKind.BIOME_SENSOR).toStack()).displayItems((p,o)->{MissionContent.PORT_ITEMS.values().forEach(i->o.accept(i.get()));if(Integrations.has("ae2"))dev.mmcrextra.pattern.PatternExpansion.ITEMS.forEach(i->o.accept(i.get()));}).build());
  ITEMS.register(bus);BLOCKS.register(bus);ENTITIES.register(bus);EXTRA_ITEMS.register(bus);EXTRA_BLOCKS.register(bus);EXTRA_ENTITIES.register(bus);MENUS.register(bus);TABS.register(bus);
 }
}
