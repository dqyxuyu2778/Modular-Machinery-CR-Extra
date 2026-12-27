package dev.mmcrextra.botania;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import velrondevs.botania.api.state.BotaniaStateProperties;
import velrondevs.botania.api.state.enums.AlfheimPortalState;
import velrondevs.botania.common.block.block_entity.AlfheimPortalBlockEntity;

/** Server observations only. The async planner never resolves a level or a block entity. */
public final class PortalIndex {
    private static final Map<ResourceLocation, PortalPositions> OPEN = new ConcurrentHashMap<>();
    private PortalIndex() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(PortalIndex::unload);
        NeoForge.EVENT_BUS.addListener(PortalIndex::chunkUnload);
        NeoForge.EVENT_BUS.addListener(PortalIndex::expire);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> OPEN.clear());
    }

    static PortalPositions positions(ResourceLocation dimension) {
        return OPEN.computeIfAbsent(dimension, id -> new PortalPositions());
    }

    static void forget(ResourceLocation dimension) {
        OPEN.remove(dimension);
    }

    static boolean mature(int ticksOpen, boolean removed) {
        return ticksOpen > 60 && !removed;
    }

    private static boolean enabled(LevelChunk chunk, BlockPos pos) {
        return chunk != null && chunk.getBlockState(pos).getOptionalValue(BotaniaStateProperties.ALFPORTAL_STATE)
                .orElse(AlfheimPortalState.OFF) != AlfheimPortalState.OFF;
    }

    public static void observe(Level level, BlockPos pos, AlfheimPortalBlockEntity portal) {
        if (!(level instanceof ServerLevel server)) return;
        var key = level.dimension().location();
        if (mature(portal.ticksOpen, portal.isRemoved()) && server.hasChunkAt(pos)
                && enabled(server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4), pos)) {
            var listener = positions(key).open(pos, level.getGameTime());
            if (listener != null) server.registerCapabilityListener(pos.immutable(), listener);
        } else {
            var index = OPEN.get(key);
            if (index != null) index.close(pos);
        }
    }

    private static void expire(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel server)) return;
        var index = OPEN.get(server.dimension().location());
        if (index == null) return;
        index.expire(server.getGameTime());
        // BlockEntity.setRemoved invalidates capabilities, including between the
        // portal's tick and Post. Never make a synchronous chunk or BE request.
        var dirty = index.invalidated();
        if (!dirty.isEmpty()) for (var pos : dirty) {
            dirty.remove(pos);
            var chunk = server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            // CHECK can instantiate pending NBT. Only a live, still-open portal can keep this pulse.
            if (chunk == null || !(chunk.getBlockEntities().get(pos) instanceof AlfheimPortalBlockEntity portal)
                    || !mature(portal.ticksOpen, portal.isRemoved()) || !enabled(chunk, pos)) index.close(pos);
        }
    }

    private static void chunkUnload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel server)) return;
        var index = OPEN.get(server.dimension().location());
        if (index != null) index.unload(event.getChunk().getPos().toLong());
    }

    private static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel server) forget(server.dimension().location());
    }

    public static boolean near(ResourceLocation dimension, BlockPos center, int radius) {
        var index = OPEN.get(dimension);
        return index != null && index.near(center, radius);
    }
}
