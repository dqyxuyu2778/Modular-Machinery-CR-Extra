package dev.mmcrextra.pattern;
import dev.mmcrextra.MMCRExtra;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.PatternInterfaceMenu;
import cn.howxu.mmcr.compat.appliedenergistics2.InterfaceScreenTitles;
import appeng.api.AECapabilities;
import appeng.api.inventories.InternalInventory;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.implementations.MenuTypeBuilder;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import java.util.*;
public final class PatternExpansion {
 public static final List<ExtraPatternKind> KINDS=List.of(new ExtraPatternKind("pattern_interface_144",144,false),new ExtraPatternKind("pattern_interface_ii_9",9,true),new ExtraPatternKind("pattern_interface_ii_36",36,true),new ExtraPatternKind("pattern_interface_ii_144",144,true));
 public static final Map<ExtraPatternKind,DeferredHolder<BlockEntityType<?>,BlockEntityType<PatternInterfaceBlockEntity>>> TYPES=new LinkedHashMap<>();
 public static final List<DeferredItem<BlockItem>> ITEMS=new ArrayList<>();
 public static final DeferredHolder<MenuType<?>,MenuType<PatternInterfaceMenu>> MENU=MMCRExtra.MENUS.register("expanded_pattern",()->MenuTypeBuilder.create(PatternInterfaceMenu::new,PatternProviderLogicHost.class)
      .withMenuTitle(host -> InterfaceScreenTitles.titleFor(host,net.minecraft.network.chat.Component.empty()))
      .buildUnregistered(MMCRExtra.extraId("expanded_pattern")));
 public static void register(IEventBus bus){
  for(var k:KINDS){
   var block=MMCRExtra.EXTRA_BLOCKS.register(k.id(),()->new ExtraPatternBlock(k,()->TYPES.get(k).get(),BlockBehaviour.Properties.of().strength(3.5F)));
   TYPES.put(k,MMCRExtra.EXTRA_ENTITIES.register(k.id(),()->BlockEntityType.Builder.of(k.entityFactory(),block.get()).build(null)));
   ITEMS.add(MMCRExtra.EXTRA_ITEMS.register(k.id(),()->new BlockItem(block.get(),new Item.Properties())));
  }
  bus.addListener(PatternExpansion::capabilities);
  var events = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
  events.addListener(BufferedPatternQueue::afterServerTick);
  events.addListener(net.neoforged.bus.api.EventPriority.LOWEST, RefundCarrier::onDrops);
  events.addListener((net.neoforged.neoforge.event.OnDatapackSyncEvent event) -> {
   if(event.getPlayer()==null)BufferedPatternQueue.reloaded();
  });
  events.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> BufferedPatternQueue.clearScheduled());
 }
 private static void capabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e){
  for(var t:TYPES.values()){
   e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,t.get(),(h,d)->h);
   e.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV,t.get(),(h,d)->(appeng.api.behaviors.GenericInternalInventory)cn.howxu.mmcr.compat.appmek.AppMekBridge.get().inventoryView(h.getLogic().getReturnInv()));
   e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,t.get(),(h,d)->h.nativeItemHandler());
   e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,t.get(),(h,d)->h.nativeFluidHandler());
  }
 }
}
