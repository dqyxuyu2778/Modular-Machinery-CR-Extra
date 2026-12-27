package dev.mmcrextra.botania;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.StampedLock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.capabilities.ICapabilityInvalidationListener;
import org.jetbrains.annotations.Nullable;

/**
 * One dimension. The server thread owns the heartbeat list; planners only access
 * the chunk index under a shared lock. No levels, block entities or controllers.
 */
final class PortalPositions {
    private final Object2ObjectLinkedOpenHashMap<BlockPos, Pulse> ordered = new Object2ObjectLinkedOpenHashMap<>();
    private final Set<BlockPos> invalidated = ConcurrentHashMap.newKeySet();
    private final Long2ObjectOpenHashMap<ArrayList<BlockPos>> chunks = new Long2ObjectOpenHashMap<>();
    private final StampedLock lock = new StampedLock();

    private final class Pulse implements ICapabilityInvalidationListener {
        final BlockPos pos;
        long tick;
        volatile boolean live = true;

        Pulse(BlockPos pos, long tick) {
            this.pos = pos;
            this.tick = tick;
        }

        @Override public boolean onInvalidate() {
            // Removal may still be in progress. Check the final state in Post.
            if (live) invalidated.add(pos);
            return live;
        }
    }

    /** Only new open intervals need a listener. The level keeps a weak reference. */
    @Nullable ICapabilityInvalidationListener open(BlockPos pos, long now) {
        var previous = ordered.getAndMoveToLast(pos);
        if (previous != null) {
            previous.tick = now;
            return null;
        }
        var key = pos.immutable();
        var pulse = new Pulse(key, now);
        ordered.put(key, pulse);
        long stamp = lock.writeLock();
        try {
            long chunk = ChunkPos.asLong(key);
            var list = chunks.get(chunk);
            if (list == null) chunks.put(chunk, list = new ArrayList<>(1));
            list.add(key);
        } finally {
            lock.unlockWrite(stamp);
        }
        return pulse;
    }

    void close(BlockPos pos) {
        var pulse = ordered.remove(pos);
        if (pulse == null) return;
        pulse.live = false;
        long stamp = lock.writeLock();
        try {
            long chunk = ChunkPos.asLong(pos);
            var list = chunks.get(chunk);
            list.remove(pos);
            if (list.isEmpty()) chunks.remove(chunk);
        } finally {
            lock.unlockWrite(stamp);
        }
    }

    void unload(long chunk) {
        long stamp = lock.writeLock();
        try {
            var list = chunks.remove(chunk);
            if (list != null) for (var pos : list) ordered.remove(pos).live = false;
        } finally {
            lock.unlockWrite(stamp);
        }
    }

    /** Last observation order makes expiration proportional to missed ticks. */
    void expire(long now) {
        while (!ordered.isEmpty()) {
            BlockPos first = ordered.firstKey();
            if (ordered.get(first).tick >= now) break;
            close(first);
        }
    }

    Set<BlockPos> invalidated() { return invalidated; }

    boolean near(BlockPos center, int radius) {
        int cx = center.getX(), cz = center.getZ();
        int x0 = (cx - radius) >> 4, x1 = (cx + radius) >> 4;
        int z0 = (cz - radius) >> 4, z1 = (cz + radius) >> 4;
        double squared = (double) radius * radius;
        long stamp = lock.readLock();
        try {
            if (chunks.isEmpty()) return false;
            // Public callers outside the 1..64 recipe range: bound work by
            // actual records, even for a radius near Integer.MAX_VALUE.
            if (radius < 1 || radius > 64) {
                for (var rows : chunks.values()) for (var pos : rows)
                    if (pos.distSqr(center) <= squared) return true;
                return false;
            }
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    var rows = chunks.get(ChunkPos.asLong(x, z));
                    if (rows == null) continue;
                    for (int i = 0; i < rows.size(); i++)
                        if (rows.get(i).distSqr(center) <= squared) return true;
                }
            }
            return false;
        } finally {
            lock.unlockRead(stamp);
        }
    }
}
