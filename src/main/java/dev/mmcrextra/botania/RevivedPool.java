package dev.mmcrextra.botania;

import cn.howxu.mmcr.api.capability.CapabilitySnapshot;
import cn.howxu.mmcr.compat.botania.ManaStorage;
import cn.howxu.mmcr.internal.port.IOPortKind;
import cn.howxu.mmcr.internal.tile.IOPortBlockEntity;
import cn.howxu.mmcr.registry.ModBlockEntities;
import cn.howxu.mmcr.util.IOType;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import velrondevs.botania.api.BotaniaAPI;
import velrondevs.botania.api.block.Wandable;
import velrondevs.botania.api.mana.*;
import velrondevs.botania.api.mana.spark.ManaSpark;
import velrondevs.botania.api.mana.spark.SparkAttachable;
import velrondevs.botania.common.block.block_entity.mana.ThrottledPacket;
import velrondevs.botania.common.helper.EntityHelper;
import velrondevs.botania.xplat.XplatAbstractions;

/** MMCR owns the single source of truth. External automation sees strictly directional views. */
public final class RevivedPool extends IOPortBlockEntity implements ManaPool, SparkAttachable, Wandable, ThrottledPacket {
    private static final int TABLET_RATE = 1000;
    private final IOPortKind port;
    private final ManaStorage tank = new ManaStorage(this::changed);
    private CapabilitySnapshot snapshot;
    private Optional<DyeColor> dye = Optional.empty();
    private boolean unloaded;
    private boolean pending;
    private int lastSent;
    private long nextSend;

    RevivedPool(BlockPos pos, BlockState state, IOPortKind port) {
        super(ModBlockEntities.BES.get(port.id()).get(), pos, state);
        this.port = port;
    }
    @Override public IOPortKind kind() { return port; }
    @Override public IOType ioType() { return port.ioType(); }
    @Override public CapabilitySnapshot capabilitySnapshot() {
        if (snapshot == null) snapshot = new CapabilitySnapshot(port.definition().bindings().stream().map(this::createCapability).toList());
        return snapshot;
    }
    ManaStorage tank() { return tank; }
    public int stored() { return tank.amount(); }
    private boolean live() {
        return !unloaded && !isRemoved() && level != null && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }
    private void changed() {
        notifyStorageChanged();
        notifyControllerOfInputChange();
        markDispatchable();
    }
    @Override public void markDispatchable() { pending = true; }
    private void publish() {
        if (!live() || level.isClientSide) return;
        pending = false;
        nextSend = level.getGameTime() + 13;
        lastSent = tank.amount();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    @Override public Level getManaReceiverLevel() { return level; }
    @Override public BlockPos getManaReceiverPos() { return worldPosition; }
    @Override public int getMaxMana() { return tank.capacity(); }
    @Override public boolean isOutputtingPower() { return ioType() == IOType.OUTPUT; }
    @Override public int getCurrentMana() { return isOutputtingPower() && live() ? stored() : 0; }
    @Override public boolean isFull() { return getAvailableSpaceForMana() == 0; }
    @Override public boolean canReceiveManaFromBursts() { return !isOutputtingPower() && live(); }
    @Override public void receiveMana(int delta) {
        if (!live() || level.isClientSide || delta == 0 || (delta < 0) != isOutputtingPower()) return;
        tank.move(Math.abs((long)delta), delta > 0, false);
    }
    @Override public boolean canAttachSpark(ItemStack stack) { return live(); }
    @Override public int getAvailableSpaceForMana() { return canReceiveManaFromBursts() ? getMaxMana() - stored() : 0; }
    @Override public boolean areIncomingTranfersDone() { return isOutputtingPower() || !live(); }
    @Override @Nullable public ManaSpark getAttachedSpark() {
        if (!live()) return null;
        var sparks = level.getEntitiesOfClass(Entity.class, new AABB(worldPosition.above()), entity -> entity instanceof ManaSpark);
        return sparks.size() == 1 ? (ManaSpark)sparks.getFirst() : null;
    }
    @Override public Optional<DyeColor> getColor() { return dye; }
    @Override public void setColor(Optional<DyeColor> value) {
        if (live() && !level.isClientSide && !dye.equals(value)) {
            dye = value;
            setChanged();
            publish();
        }
    }
    @Override public boolean onUsedByWand(@Nullable Player player, ItemStack wand, Direction face) {
        publish();
        return true;
    }
    void exchange() {
        if (!live() || level.isClientSide) return;
        boolean out = isOutputtingPower();
        if (out ? stored() > 0 : stored() < getMaxMana()) {
            for (var entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition), Entity::isAlive)) {
                var mana = XplatAbstractions.INSTANCE.findManaItem(entity.getItem());
                if (mana == null || !(out ? mana.canReceiveManaFromPool(this) : mana.canExportManaToPool(this))) continue;
                long limit = out ? (long)mana.getMaxMana() - mana.getMana() : mana.getMana();
                int moved = (int)tank.move(Math.min(TABLET_RATE, limit), !out, true);
                if (moved == 0) continue;
                mana.addMana(out ? moved : -moved);
                tank.move(moved, !out, false);
                EntityHelper.syncItem(entity);
            }
        }
        if (pending && (level.getGameTime() >= nextSend || (stored() == 0) != (lastSent == 0)
                || stored() == getMaxMana())) publish();
    }
    @Override public void onLoad() {
        super.onLoad();
        unloaded = false;
        initializeAvailabilityBaseline();
        if (level != null) BotaniaAPI.instance().getManaNetworkInstance().fireManaNetworkEvent(this, ManaBlockType.POOL, ManaNetworkAction.ADD);
    }
    private void depart() {
        if (unloaded) return;
        unloaded = true;
        if (level != null) BotaniaAPI.instance().getManaNetworkInstance().fireManaNetworkEvent(this, ManaBlockType.POOL, ManaNetworkAction.REMOVE);
    }
    @Override public void onChunkUnloaded() { depart(); super.onChunkUnloaded(); }
    @Override public void setRemoved() { depart(); super.setRemoved(); }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        CompoundTag mana = new CompoundTag();
        mana.putInt("amount", stored());
        dye.ifPresent(c -> mana.putInt("color", c.getId()));
        tag.put("mana", mana);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        beginLoadingAdditional();
        try {
            super.loadAdditional(tag, lookup);
            CompoundTag mana = tag.getCompound("mana");
            tank.setAmount(mana.getLong("amount"));
            dye = mana.contains("color") ? Optional.of(DyeColor.byId(mana.getInt("color"))) : Optional.empty();
            lastSent = stored();
            pending = false;
        } finally {
            endLoadingAdditional();
            initializeAvailabilityBaseline();
        }
    }
}
