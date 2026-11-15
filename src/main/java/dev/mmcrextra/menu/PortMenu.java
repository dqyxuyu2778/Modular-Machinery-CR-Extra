package dev.mmcrextra.menu;
import dev.mmcrextra.MissionContent;
import dev.mmcrextra.integration.CorePortEntity;
import cn.howxu.mmcr.internal.menu.AbstractMachineMenu;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import java.util.*;
/** Read-only native MMCR container, with the original player inventory layout. */
public final class PortMenu extends AbstractMachineMenu {
 public final CorePortEntity host;
 private final Player viewer;
 public List<Component> lines=List.of();
 public PortMenu(int id,Inventory inv,net.minecraft.network.RegistryFriendlyByteBuf buf){this(id,inv,(CorePortEntity)inv.player.level().getBlockEntity(buf.readBlockPos()));}
 public PortMenu(int id,Inventory inv,CorePortEntity host){super(MissionContent.PORT_MENU.get(),id);this.host=Objects.requireNonNull(host);viewer=inv.player;addPlayerSlots(inv,47);}
 @Override public boolean stillValid(Player p){return !host.isRemoved()&&p.canInteractWithBlock(host.getBlockPos(),4);}
 @Override public boolean clickMenuButton(Player p,int id){if(stillValid(p)&&host instanceof dev.mmcrextra.batch.BatchHatch batch&&id>=200&&id<=203){batch.changeTime(new int[]{-200,-20,20,200}[id-200]);broadcastChanges();return true;}return super.clickMenuButton(p,id);}
 @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
 @Override public void broadcastChanges(){super.broadcastChanges();if(viewer instanceof net.minecraft.server.level.ServerPlayer p){var current=host.displayLines();if(!current.equals(lines)){lines=current;net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,new PortData(containerId,lines));}}}
}
