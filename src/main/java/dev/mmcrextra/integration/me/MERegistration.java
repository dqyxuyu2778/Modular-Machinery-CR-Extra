package dev.mmcrextra.integration.me;
import dev.mmcrextra.*;
import dev.mmcrextra.integration.*;
import dev.mmcrextra.menu.MEOutputMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
public final class MERegistration {
 public static final DeferredHolder<MenuType<?>,MenuType<MEOutputMenu>> OUTPUT_MENU=MMCRExtra.MENUS.register("me_output",()->appeng.menu.implementations.MenuTypeBuilder.<MEOutputMenu,MECorePortEntity>create(MEOutputMenu::new,MECorePortEntity.class).buildUnregistered(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MMCRExtra.MOD_ID,"me_output")));
 public static void register(net.neoforged.bus.api.IEventBus bus){bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->MissionContent.PORT_ENTITIES.forEach((kind,type)->{if(kind.me)e.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,type.get(),(be,side)->(MECorePortEntity)be);}));}
}
