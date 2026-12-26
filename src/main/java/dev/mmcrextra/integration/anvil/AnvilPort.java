package dev.mmcrextra.integration.anvil;

import cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact;
import dev.dubhe.anvilcraft.api.power.IPowerConsumer;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import dev.mmcrextra.integration.CorePortEntity;
import dev.mmcrextra.integration.CorePortKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import java.util.Map;

/** AnvilCraft's own ServerBlockEntityEventListener adds/removes this IPowerComponent. */
final class AnvilPort extends CorePortEntity implements IPowerConsumer, GridNode.Host {
    private PowerGrid grid;
    private PowerGrid lastGrid;
    private int lastFree = Integer.MIN_VALUE;
    private boolean unloading;
    private final GridNode node = new GridNode() {
        @Override Object network() { return liveGrid(); }
        @Override int remaining() {
            PowerGrid g = liveGrid();
            return g == null ? 0 : g.getRemaining();
        }
        @Override void changed() {
            PowerGrid g = liveGrid();
            if (g != null && !PowerGrid.isServerClosing) {
                // Marking alone waits up to a power tick. Recount at the edges of a job so a
                // second lane in this same tick can never spend the same spare capacity.
                g.markChanged();
                g.flush();
            }
        }
    };

    AnvilPort(BlockPos pos, BlockState state, CorePortKind kind) { super(pos, state, kind); }

    private PowerGrid liveGrid() {
        return !unloading && !isRemoved() && level instanceof ServerLevel && grid != null
                && grid.getLevel() == level && !grid.isMarkedRemoval() ? grid : null;
    }

    @Override public GridNode gridNode() { return node; }
    @Override public Level getCurrentLevel() { return getLevel(); }
    @Override public BlockPos getPos() { return getBlockPos(); }
    @Override public PowerGrid getGrid() { return grid; }
    @Override public void setGrid(PowerGrid value) { grid = value; }
    @Override public int getInputPower() { return node.demand(); }

    @Override public long storedAmount() { return node.demand(); }
    @Override public String details() {
        var g = liveGrid();
        if (g == null || g.getComponentCount() == 1) return "offline";
        return g.isWorking() ? "connected" : "overloaded";
    }

    @Override public List<Component> displayLines() {
        var lines = new java.util.ArrayList<>(super.displayLines());
        var g = liveGrid();
        if (g != null && g.getComponentCount() > 1) {
            lines.add(Component.translatable("gui.mmcr_extra.anvil_grid.balance", g.getConsume(), g.getGenerate()));
            lines.add(Component.translatable("gui.mmcr_extra.anvil_grid.remaining", g.getRemaining()));
        }
        return List.copyOf(lines);
    }

    @Override public Map<ResourceLocation, Fact> availability(ResourceLocation family) {
        return Map.of(family, new Fact(Math.max(0, node.remaining()), 0, 0));
    }

    @Override public void tickCore() {
        if (!(level instanceof ServerLevel)) return;
        var g = liveGrid();
        int free = g == null ? 0 : g.getRemaining();
        if (free != lastFree || g != lastGrid) {
            lastGrid = g;
            lastFree = free;
            signalChanged();
        }
    }

    private void detach() {
        if (unloading) return;
        unloading = true;
        node.clear();
        lastGrid = null;
        // The native unload event owns grid topology, including the synchronous recount.
        if (grid != null) grid.markChanged();
    }
    @Override public void onLoad() { unloading = false; super.onLoad(); }
    @Override public void setRemoved() { detach(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { detach(); super.onChunkUnloaded(); }
}
