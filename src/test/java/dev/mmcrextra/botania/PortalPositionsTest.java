package dev.mmcrextra.botania;

import java.util.HashSet;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PortalPositionsTest {
    @Test void onlyLivePortalsBeyondTheOpeningDelayCanRetainAnInvalidatedPulse() {
        assertFalse(PortalIndex.mature(0, false)); // replacement at the same position
        assertFalse(PortalIndex.mature(60, false));
        assertTrue(PortalIndex.mature(61, false));
        assertFalse(PortalIndex.mature(61, true));
    }

    @Test void heartbeatExpiryReopenAndSameTickInvalidation() {
        var index = new PortalPositions();
        var a = new BlockPos(-1, 2, 17);
        var b = new BlockPos(-15, 4, 18);
        var old = index.open(a, 9);
        index.open(b, 9);
        assertNotNull(old);
        assertNull(index.open(a, 10));
        index.expire(10);
        assertTrue(index.near(a, 1));
        assertFalse(index.near(b, 1));
        assertTrue(old.onInvalidate());
        assertTrue(index.invalidated().remove(a));
        index.close(a);
        assertFalse(old.onInvalidate());
        assertFalse(index.near(a, 16));
        assertNotNull(index.open(a, 10));
        index.expire(11);
        assertFalse(index.near(a, 1));
    }

    @Test void chunkUnloadKeepsNeighboursAndThreeDimensionalEdges() {
        var index = new PortalPositions();
        var a = new BlockPos(-16, 30, -1);
        var b = a.west();
        var c = a.east();
        index.open(a, 1);
        index.open(b, 1);
        index.open(c, 1);
        assertTrue(index.near(a.above(64), 64));
        assertFalse(index.near(a.above(65), 64));
        index.unload(ChunkPos.asLong(a));
        assertFalse(index.near(c, 1));
        assertTrue(index.near(c, 2));
        index.unload(ChunkPos.asLong(b));
        assertFalse(index.near(a, 64));
    }

    @Test void dimensionsAndUnloadAreIndependent() {
        var first = ResourceLocation.parse("fixture:first");
        var second = ResourceLocation.parse("fixture:second");
        try {
            PortalIndex.positions(first).open(BlockPos.ZERO, 1);
            assertFalse(PortalIndex.near(second, BlockPos.ZERO, 64));
            PortalIndex.positions(second).open(BlockPos.ZERO, 2);
            PortalIndex.forget(first);
            assertFalse(PortalIndex.near(first, BlockPos.ZERO, 64));
            assertTrue(PortalIndex.near(second, BlockPos.ZERO, 64));
            PortalIndex.forget(second);
            assertFalse(PortalIndex.near(second, BlockPos.ZERO, 64));
        } finally {
            PortalIndex.forget(first);
            PortalIndex.forget(second);
        }
    }

    @Test void randomizedEquivalenceWithFullScanIncludingNegativeChunks() {
        var random = new Random(628771);
        var index = new PortalPositions();
        var known = new HashSet<BlockPos>();
        for (int i = 0; i < 1024; i++) {
            var cursor = new BlockPos.MutableBlockPos(random.nextInt(1025)-512, random.nextInt(181)-64,
                    random.nextInt(1025)-512);
            known.add(cursor.immutable());
            index.open(cursor, 1);
            cursor.set(2000, 2000, 2000);
        }
        for (int i = 0; i < 2048; i++) {
            var center = new BlockPos(random.nextInt(1025)-512, random.nextInt(181)-64, random.nextInt(1025)-512);
            int r = random.nextInt(64) + 1;
            boolean want = known.stream().anyMatch(p -> p.distSqr(center) <= r * r);
            assertEquals(want, index.near(center, r));
            if (i % 29 == 0) {
                index.unload(ChunkPos.asLong(center));
                known.removeIf(p -> ChunkPos.asLong(p) == ChunkPos.asLong(center));
            }
        }
    }

    @Test void concurrentPlanningNeverNeedsTheWorldOrObservesAnotherChunk() throws Exception {
        var index = new PortalPositions();
        var fixed = BlockPos.ZERO;
        index.open(fixed, 1);
        try (var workers = Executors.newFixedThreadPool(3)) {
            var a = workers.submit(() -> {
                for (int i = 0; i < 6000; i++) assertTrue(index.near(fixed, 16));
            });
            var b = workers.submit(() -> {
                for (int i = 0; i < 6000; i++) assertFalse(index.near(fixed.north(70), 16));
            });
            for (int i = 0; i < 2000; i++) {
                var next = fixed.east(16 + i % 64);
                index.open(next, 1);
                index.unload(ChunkPos.asLong(next));
            }
            a.get(10, TimeUnit.SECONDS);
            b.get(10, TimeUnit.SECONDS);
        }
    }
}
