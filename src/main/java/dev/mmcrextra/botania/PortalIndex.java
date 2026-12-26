package dev.mmcrextra.botania;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import velrondevs.botania.api.state.BotaniaStateProperties;
import velrondevs.botania.api.state.enums.AlfheimPortalState;
import velrondevs.botania.common.block.block_entity.AlfheimPortalBlockEntity;

/** The async planner reads only immutable coordinates. No chunk loads or controller-radius world scans. */
public final class PortalIndex {
    private static final Map<ResourceLocation,Map<BlockPos,Long>> OPEN = new ConcurrentHashMap<>();
    private PortalIndex() {}
    static void register() {
        NeoForge.EVENT_BUS.addListener(PortalIndex::unload);
        NeoForge.EVENT_BUS.addListener(PortalIndex::expire);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> OPEN.clear());
    }

    public static void observe(Level level, BlockPos pos, AlfheimPortalBlockEntity portal) {
        if (level.isClientSide) return;
        var key = level.dimension().location();
        if (portal.ticksOpen > 60 && !portal.isRemoved()
                && level.getBlockState(pos).getOptionalValue(BotaniaStateProperties.ALFPORTAL_STATE).orElse(AlfheimPortalState.OFF)
                    != AlfheimPortalState.OFF) {
            OPEN.computeIfAbsent(key,k -> new ConcurrentHashMap<>()).put(pos.immutable(),level.getGameTime());
        } else {
            var rows = OPEN.get(key);
            if (rows != null) rows.remove(pos);
        }
    }

    private static void expire(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        if (level.isClientSide) return;
        var rows = OPEN.get(level.dimension().location());
        if (rows == null || rows.isEmpty()) return;
        long now = level.getGameTime();
        rows.entrySet().removeIf(e -> e.getValue() < now || !level.hasChunkAt(e.getKey())
                || !(level.getBlockEntity(e.getKey()) instanceof AlfheimPortalBlockEntity));
    }

    private static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level && !level.isClientSide) OPEN.remove(level.dimension().location());
    }

    public static boolean near(ResourceLocation dimension, BlockPos center, int radius) {
        var rows = OPEN.get(dimension);
        if (rows == null) return false;
        for (var pos : rows.keySet()) if (pos.distSqr(center) <= radius * radius) return true;
        return false;
    }
}

