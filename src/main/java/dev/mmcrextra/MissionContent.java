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
   var block=MMCRExtra.BLOCKS.register(kind.id(),()->new CorePortBlock(kind));PORT_BLOCKS.put(kind,block);PORT_ITEMS.put(kind,MMCRExtra.ITEMS.registerSimpleBlockItem(block));
   PORT_ENTITIES.put(kind,MMCRExtra.ENTITIES.register(kind.id(),()->BlockEntityType.Builder.of(kind.entityFactory(),block.get()).build(null)));
  }
  CoreRequirement.register();
  if(Integrations.has("neovitae"))dev.mmcrextra.integration.spiritus.SpiritusRequirement.register();
  if(Integrations.has("apothic_enchanting"))dev.mmcrextra.integration.apotheosis.ApotheosisRequirement.register();
  cn.howxu.mmcr.api.recipe.OutputRegistry.register(CoreOutput.TYPE);

  if(Integrations.has("ae2"))dev.mmcrextra.integration.me.MERegistration.register(bus);
  if(Integrations.has("thaumaturge"))dev.mmcrextra.integration.essentia.EssentiaPort.register(bus);
  bus.addListener(dev.mmcrextra.menu.PortData::register);
 }
}
