package dev.mmcrextra.attachment;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AttachmentChunkTest {
    @Test void chunksDependOnHorizontalOriginIncludingNegativeEdgesAndHoles() {
        var offsets = Set.of(new BlockPos(0, 1, 0), new BlockPos(1, 1, 0), new BlockPos(0, -1, 1),
                new BlockPos(0, 64, 0), new BlockPos(-48, 0, 32));
        for (int x : new int[]{-17, -16, -1, 0, 15, 16}) {
            for (int z : new int[]{-17, -16, -1, 0, 15, 16}) {
                var origin = new BlockPos(x, 42, z);
                var required = new LinkedHashSet<Long>();
                for (var relative : offsets) required.add(ChunkPos.asLong(origin.offset(relative)));
                var actual = ExtraAttachments.Matcher.chunkChecks(origin, offsets);
                assertEquals(required.size(), actual.size());
                for (var pos : actual) {
                    assertTrue(offsets.contains(pos.subtract(origin)));
                    assertTrue(required.remove(ChunkPos.asLong(pos)));
                }
                assertTrue(required.isEmpty());
            }
        }
    }

    @Test void denseProbeOnlyChecksItsActualChunksAndEmptyProbeStaysEmpty() {
        var offsets = new LinkedHashSet<BlockPos>();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
            for (int y = 0; y < 16; y++) offsets.add(new BlockPos(x, y, z));
        assertEquals(1, ExtraAttachments.Matcher.chunkChecks(BlockPos.ZERO, offsets).size());
        assertEquals(4, ExtraAttachments.Matcher.chunkChecks(new BlockPos(-1, 0, -1), offsets).size());
        assertTrue(ExtraAttachments.Matcher.chunkChecks(BlockPos.ZERO, Set.of()).isEmpty());
    }
}
