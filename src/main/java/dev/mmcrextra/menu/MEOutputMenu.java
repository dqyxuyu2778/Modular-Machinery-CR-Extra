package dev.mmcrextra.menu;
import dev.mmcrextra.integration.MECorePortEntity;
public final class MEOutputMenu extends appeng.menu.AEBaseMenu {
 private final MECorePortEntity host;
 private final appeng.helpers.externalstorage.GenericStackInv displayed=new appeng.helpers.externalstorage.GenericStackInv(null,9);
 public MEOutputMenu(net.minecraft.world.inventory.MenuType<?> type,int id,net.minecraft.world.entity.player.Inventory inv,MECorePortEntity host){super(type,id,inv,host);this.host=host;createPlayerInventorySlots(inv);var wrapper=displayed.createMenuWrapper();for(int i=0;i<9;i++)addSlot(new appeng.menu.slot.InaccessibleSlot(wrapper,i),appeng.menu.SlotSemantics.STORAGE);}
 @Override public void broadcastChanges(){if(isServerSide()){var stored=host.storedStacks();for(int i=0;i<9;i++)displayed.setStack(i,i<stored.size()?stored.get(i):null);}super.broadcastChanges();}
}
