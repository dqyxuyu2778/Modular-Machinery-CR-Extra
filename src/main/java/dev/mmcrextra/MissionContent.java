package dev.mmcrextra;
import dev.mmcrextra.integration.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.*;
import net.neoforged.bus.api.IEventBus;
import java.util.*;
public final class MissionContent {
 public static final Map<CorePortKind,DeferredBlock<CorePortBlock>> PORT_BLOCKS=new EnumMap<>(CorePortKind.class);
 public static final Map<CorePortKind,DeferredItem<BlockItem>> PORT_ITEMS=new EnumMap<>(CorePortKind.class);
 public static final Map<CorePortKind,DeferredHolder<BlockEntityType<?>,BlockEntityType<CorePortEntity>>> PORT_ENTITIES=new EnumMap<>(CorePortKind.class);
 public static final DeferredHolder<MenuType<?>,MenuType<dev.mmcrextra.menu.PortMenu>> PORT_MENU=MMCRExtra.MENUS.register("port",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(dev.mmcrextra.menu.PortMenu::new));
 public static void register(IEventBus bus){
  for(var kind:CorePortKind.values())if(Integrations.enabled(kind)){
   var blocks=kind.nativeNamespace()?MMCRExtra.EXTRA_BLOCKS:MMCRExtra.BLOCKS;
   var items=kind.nativeNamespace()?MMCRExtra.EXTRA_ITEMS:MMCRExtra.ITEMS;
   var entities=kind.nativeNamespace()?MMCRExtra.EXTRA_ENTITIES:MMCRExtra.ENTITIES;
   var block=blocks.register(kind.id(),()->kind==CorePortKind.OPTICAL_BEAM_INPUT
           ?dev.mmcrextra.integration.optical.OpticalPortFactory.block(kind):new CorePortBlock(kind));PORT_BLOCKS.put(kind,block);PORT_ITEMS.put(kind,items.registerSimpleBlockItem(block));
   PORT_ENTITIES.put(kind,entities.register(kind.id(),()->BlockEntityType.Builder.of(kind.entityFactory(),block.get()).build(null)));
  }
  CoreRequirement.register();
  if (Integrations.has("botania") && java.nio.file.Files.isRegularFile(net.neoforged.fml.ModList.get()
          .getModFileById("botania").getFile().findResource("velrondevs/botania/api/BotaniaCapabilities.class")))
      dev.mmcrextra.botania.PortalCondition.register();
  if(Integrations.has("goety"))dev.mmcrextra.integration.goety.SoulEnergyRequirement.register();
  if(Integrations.has("neovitae"))dev.mmcrextra.integration.meteor.MeteorRequirement.register();
  dev.mmcrextra.integration.world.WorldConditionRequirement.register();
  if(Integrations.has("thaumaturge"))dev.mmcrextra.integration.aura.AuraRequirement.register();
  if(Integrations.enabled(CorePortKind.ANVIL_GRID_INPUT))dev.mmcrextra.integration.anvil.GridRequirement.register();
  if(Integrations.enabled(CorePortKind.OPTICAL_BEAM_INPUT))dev.mmcrextra.integration.optical.OpticalRequirement.register();
  if(Integrations.enabled(CorePortKind.DRAGON_BREATH_INPUT))dev.mmcrextra.integration.dragon.DragonBreathRequirement.register();
  if(Integrations.has("neovitae"))dev.mmcrextra.integration.spiritus.SpiritusRequirement.register();
  if(Integrations.has("apothic_enchanting"))dev.mmcrextra.integration.apotheosis.ApotheosisRequirement.register();
  cn.howxu.mmcr.api.recipe.OutputRegistry.register(CoreOutput.TYPE);

  if(Integrations.has("ae2"))dev.mmcrextra.integration.me.MERegistration.register(bus);
  if(Integrations.has("thaumaturge"))dev.mmcrextra.integration.essentia.EssentiaPort.register(bus);
  if(Integrations.has("astralsorcery"))dev.mmcrextra.integration.lumen.LumenPort.register(bus);
  if(Integrations.has("elementalcraft"))dev.mmcrextra.integration.element.ElementPort.register(bus);
  if(Integrations.has("embers"))dev.mmcrextra.integration.ember.EmberPort.register(bus);
  bus.addListener(dev.mmcrextra.menu.PortData::register);
 }
}
