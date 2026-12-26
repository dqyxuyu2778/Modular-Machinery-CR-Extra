package dev.mmcrextra.integration;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import java.lang.ref.WeakReference;
import java.util.*;

/** Whole sensor chunk, not the controller position. All access occurs on the logical server. */
final class BiomeSamples {
    private record Sample(WeakReference<LevelChunk> chunk, Set<ResourceLocation> biomes) {}
    private static final Map<ServerLevel, BiomeSamples> LEVELS = new WeakHashMap<>();
    private final Map<Long, Sample> samples = new HashMap<>();
    private long gameTime = Long.MIN_VALUE;

    static Set<ResourceLocation> read(ServerLevel world, BlockPos pos) {
        var cache = LEVELS.computeIfAbsent(world, ignored -> new BiomeSamples());
        long now = world.getGameTime();
        if (cache.gameTime != now) {
            cache.gameTime = now;
            cache.samples.clear();
        }
        int x = pos.getX() >> 4, z = pos.getZ() >> 4;
        var chunk = world.getChunkSource().getChunkNow(x, z);
        if (chunk == null) return Set.of();
        long key = ChunkPos.asLong(x, z);
        var previous = cache.samples.get(key);
        if (previous != null && previous.chunk.get() == chunk) return previous.biomes;
        var found = new HashSet<ResourceLocation>();
        for (var section : chunk.getSections()) {
            section.getBiomes().getAll(h -> h.unwrapKey().ifPresent(k -> found.add(k.location())));
        }
        var result = Set.copyOf(found);
        cache.samples.put(key, new Sample(new WeakReference<>(chunk), result));
        return result;
    }

    static void reset() { LEVELS.clear(); }
}
