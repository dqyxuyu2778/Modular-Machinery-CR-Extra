package dev.mmcrextra.integration.optional;

import cn.howxu.mmcr.api.capability.status.ExecutionStatus;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import dev.mmcrextra.api.enchant.*;
import dev.mmcrextra.integration.*;
import dev.mmcrextra.integration.apotheosis.ApotheosisRequirement;
import dev.mmcrextra.integration.apotheosis.ApotheosisStats;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class ApotheosisPort extends CorePortEntity {
    private StatSnapshot previous = StatSnapshot.EMPTY;
    private long revision = Long.MIN_VALUE;

    public ApotheosisPort(BlockPos p, BlockState s, CorePortKind kind) { super(p, s, kind); }

    @Override public void refreshSensors() {
        var current = enchanting.sample();
        long version = IndustrialEnchanting.server().version();
        if (!previous.equals(current) || revision != version) {
            previous = current;
            revision = version;
            signalChanged();
        }
    }

    @Override public void setRemoved() { enchanting.clear(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { enchanting.clear(); super.onChunkUnloaded(); }
    @Override public String details() { return ApotheosisStats.read(this).details(); }

    /** Published controller diagnosis only, no structure scan or simulated recipe during display. */
    @Nullable public Component rejection() {
        if (!(level instanceof ServerLevel world) || !world.getServer().isSameThread()) return null;
        var linked = linkedControllerPositions();
        if (linked.size() != 1) return null;
        var pos = linked.iterator().next();
        var chunk = world.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null || !(chunk.getBlockEntities().get(pos) instanceof MachineControllerBlockEntity c)
                || c.isRemoved()) return null;
        var runtime = c.currentRuntimeSnapshot();
        var problem = describe(runtime.crafting().failure());
        return problem != null ? problem : describe(runtime.factory().failure());
    }

    @Nullable private Component describe(@Nullable ExecutionStatus status) {
        if (status == null || !ApotheosisRequirement.TYPE.id().equals(status.source())) return null;
        var details = status.details();
        if (!details.containsKey("attribute")) return null;
        var key = ResourceLocation.tryParse(details.get("attribute"));
        if (key == null) return null;
        // A persisted failure may have been recorded by another version.
        try {
            var range = new StatRange(details.containsKey("min") ? Double.valueOf(details.get("min")) : null,
                    details.containsKey("max") ? Double.valueOf(details.get("max")) : null);
            var stats = enchanting.published();
            if (!stats.valid() || stats.supports(key) && range.matches(stats.value(key))) return null;
            return EnchantText.status(IndustrialEnchanting.server(), key, range, stats);
        } catch (IllegalArgumentException invalidBound) {
            return null;
        }
    }

    @Override public List<Component> displayLines() {
        var frame = enchanting.published();
        if (!frame.valid()) return List.of(Component.translatable("failure.mmcr_extra.enchant.invalid"));
        var data = IndustrialEnchanting.server();
        var lines = new ArrayList<Component>();
        for (var id : EnchantText.ordered(data, frame.values().keySet())) {
            var line = EnchantText.current(data, id, frame.value(id));
            lines.add(IndustrialEnchanting.isNative(id) ? line : EnchantText.onPanel(line));
        }
        var failure = rejection();
        if (failure != null) lines.add(failure);
        return List.copyOf(lines);
    }
}
