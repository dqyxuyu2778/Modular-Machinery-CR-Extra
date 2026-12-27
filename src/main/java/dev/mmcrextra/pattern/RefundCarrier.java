package dev.mmcrextra.pattern;

import appeng.helpers.patternprovider.PatternProviderLogic;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.HostedPatternInventory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * A storage callback can break its source port synchronously while AE is inserting
 * materials. At that point MMCR has not yet subtracted the actual insertion. Defer
 * only this carrier until both the hosted and the native return call have unwound. The original event still owns cancellation.
 * A scope belongs to one port, on the server stack, never to a whole network.
 */
public final class RefundCarrier {
    public enum Path { HOSTED, RETURN_SLOTS }
    private boolean hosted, slots;
    private BlockDropsEvent drops;
    private ItemEntity carrier;

    public boolean enter(Path path) {
        if (path == Path.HOSTED) {
            if (hosted) return false;
            hosted = true;
        } else {
            if (slots) return false;
            slots = true;
        }
        return true;
    }

    public boolean active() { return hosted || slots; }

    public void leave(Path path, PatternInterfaceBlockEntity host) {
        if (path == Path.HOSTED) hosted = false;
        else slots = false;
        if (active() || carrier == null) return;
        var event = drops;
        var item = carrier;
        drops = null;
        carrier = null;
        release(host, event, item);
    }

    static void onDrops(BlockDropsEvent event) {
        if (!(event.getBlockEntity() instanceof BufferedHost host)) return;
        var scope = host.mmcrExtra$activeRefund();
        if (scope == null || scope.carrier != null) return;
        var iter = event.getDrops().iterator();
        while (iter.hasNext()) {
            var entity = iter.next();
            var item = entity.getItem();
            if (!item.is(event.getState().getBlock().asItem())) continue;
            var data = item.get(DataComponents.BLOCK_ENTITY_DATA);
            if (data == null || !(scope.hosted && data.contains(HostedPatternInventory.SAVE_KEY)
                    || scope.slots && data.contains(PatternProviderLogic.NBT_RETURN_INV))) continue;
            iter.remove();
            scope.drops = event;
            scope.carrier = entity;
            break;
        }
    }

    public static void writeRemaining(HostedPatternInventory inventory, CompoundTag tag,
                                      net.minecraft.core.HolderLookup.Provider registries, long now) {
        tag.remove(HostedPatternInventory.SAVE_KEY);
        inventory.write(tag, registries, now);
        for (var record : tag.getList(HostedPatternInventory.SAVE_KEY, Tag.TAG_COMPOUND)) {
            ((CompoundTag) record).putString("gate", HostedPatternInventory.Gate.REFUND.name());
        }
    }

    private static void release(PatternInterfaceBlockEntity host, BlockDropsEvent drops, ItemEntity carrier) {
        if (drops.isCanceled() || carrier.isRemoved()) return;
        var world = drops.getLevel();
        var item = carrier.getItem();
        var tag = item.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains(HostedPatternInventory.SAVE_KEY)) {
            writeRemaining(host.hostedPatterns(), tag, world.registryAccess(), world.getGameTime());
        }
        // MMCR preserves these slots on clearContent(). AE2 applies the actual move *after*
        // MEStorage.insert returns. Keep all other components and reservations unchanged.
        if (tag.contains(PatternProviderLogic.NBT_RETURN_INV)) {
            tag.put(PatternProviderLogic.NBT_RETURN_INV, host.getLogic().getReturnInv().writeToTag(world.registryAccess()));
        }
        item.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(tag));
        world.addFreshEntity(carrier);
    }
}
