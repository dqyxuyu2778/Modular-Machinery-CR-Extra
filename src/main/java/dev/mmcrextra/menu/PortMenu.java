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
 public static final int BATCH_BASE = 200;
 private static final int[] DELTAS = {-200, -20, 20, 200};
 public static int batchDelta(int index) { return DELTAS[index]; }
 private long revision = Long.MIN_VALUE, nextRefresh;
 public List<Component> lines=List.of();
 public PortMenu(int id,Inventory inv,net.minecraft.network.RegistryFriendlyByteBuf buf){this(id,inv,(CorePortEntity)inv.player.level().getBlockEntity(buf.readBlockPos()));}
 public PortMenu(int id,Inventory inv,CorePortEntity host){super(MissionContent.PORT_MENU.get(),id);this.host=Objects.requireNonNull(host);viewer=inv.player;bindInputIsolation(cn.howxu.mmcr.internal.menu.InputIsolationMenuState.forPort(host));addPlayerSlots(inv,47);}
 @Override public boolean stillValid(Player p){return !host.isRemoved()&&p.canInteractWithBlock(host.getBlockPos(),4);}
 @Override public boolean clickMenuButton(Player p, int id) {
  if (id < BATCH_BASE || id >= BATCH_BASE + DELTAS.length) return super.clickMenuButton(p, id);
  if (p != viewer || p.containerMenu != this || p.isSpectator() || !stillValid(p)
      || p.level() != host.getLevel() || !(host instanceof dev.mmcrextra.batch.BatchHatch batch)) return false;
  batch.changeTime(batchDelta(id - BATCH_BASE));
  broadcastChanges();
  return true;
 }
 @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
 @Override public void broadcastChanges() {
  super.broadcastChanges();
  if (!(viewer instanceof net.minecraft.server.level.ServerPlayer p) || host.isRemoved()) return;
  long now = p.level().getGameTime();
  if (revision == host.storageRevision() && now < nextRefresh) return;
  revision = host.storageRevision();
  nextRefresh = now + 10;
  var current = host.displayLines();
  if (current.equals(lines)) return;
  lines = List.copyOf(current);
  net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new PortData(containerId, lines));
 }
}
