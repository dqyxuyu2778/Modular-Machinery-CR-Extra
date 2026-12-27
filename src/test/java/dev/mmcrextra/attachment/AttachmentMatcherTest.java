package dev.mmcrextra.attachment;

import cn.howxu.mmcr.api.machine.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttachmentMatcherTest {
    private static final String ID = "test:attachment_matcher";
    private static final String FIXTURE = """
        [
          {"id":"parent","requires":["main"],"blocks":[
             {"x":0,"y":0,"z":0,"block":"minecraft:stone"},
             {"x":1,"y":2,"z":3,"block":"minecraft:stone","tags":["first"]}]},
          {"id":"child","requires":["parent"],"blocks":[
             {"x":1,"y":2,"z":3,"block":"minecraft:dirt","tags":["second"]},
             {"x":17,"y":0,"z":0,"any_of":["minecraft:dirt","minecraft:stone"]}]},
          {"id":"shadow","requires":["parent"],"blocks":[
             {"x":1,"y":2,"z":3,"block":"minecraft:dirt"}]},
          {"id":"other","blocks":[{"x":2,"y":2,"z":3,"block":"minecraft:stone"}]}
        ]
        """;

    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach void clear() { ExtraAttachments.clear(ID); }

    private static BlockArray base() {
        return new BlockArray(Map.of(BlockPos.ZERO, new BlockPredicate.OfBlock(Blocks.COBBLESTONE)),
                Map.of(BlockPos.ZERO, List.of("base")), Map.of(BlockPos.ZERO, 'M'));
    }

    @Test void nativeRotationAllFacesAndVerticalRollsKeepFirstPredicateAndUniqueCounts() {
        var machine = ResourceLocation.parse(ID);
        ExtraAttachments.replace(ID, FIXTURE);
        var matcher = new ExtraAttachments.Matcher();
        var base = base();
        var origin = new BlockPos(-17, 80, 31);
        for (var facing : Direction.values()) for (var roll : Direction.Plane.HORIZONTAL) {
            assertTrue(matcher.prepare(machine, base, facing, roll, origin));
            assertEquals(11L, matcher.available(pos -> true));
            var result = matcher.selected(11);
            assertEquals(List.of("child", "other", "parent"), List.copyOf(result.active()));
            assertEquals(4, result.pattern().pattern().size());
            assertEquals('M', result.pattern().symbolsByPosition().get(BlockPos.ZERO));
            assertTrue(result.pattern().get(BlockPos.ZERO).matches(Blocks.COBBLESTONE.defaultBlockState()));
            var expected = new ArrayList<BlockPos>();
            for (var p : List.of(new BlockPos(1, 2, 3), new BlockPos(17, 0, 0), new BlockPos(2, 2, 3)))
                expected.add(origin.offset(BlockRotator.rotateSouthTo(p, facing, roll)));
            var parent = expected.getFirst().subtract(origin);
            assertTrue(result.pattern().get(parent).matches(Blocks.STONE.defaultBlockState()));
            assertEquals(List.of("first"), result.pattern().tagsAt(parent));
            assertEquals(expected, matcher.additions());
            assertEquals(3, matcher.modifierIds().size());
            assertSame(result, matcher.selected(11));
            assertSame(base, matcher.selected(0).pattern());
            assertTrue(matcher.additions().isEmpty());
            assertTrue(matcher.modifierIds().isEmpty());
        }
    }

    @Test void chunksAreCheckedOnceAndNeverCachedAcrossAvailabilityChanges() {
        var matcher = new ExtraAttachments.Matcher();
        ExtraAttachments.replace(ID, FIXTURE);
        var base = base();
        matcher.prepare(ResourceLocation.parse(ID), base, Direction.SOUTH, Direction.SOUTH, BlockPos.ZERO);
        var seen = new HashSet<Long>();
        assertEquals(11L, matcher.available(pos -> {
            assertTrue(seen.add(ChunkPos.asLong(pos)));
            return true;
        }));
        assertEquals(2, seen.size());
        assertEquals(9L, matcher.available(pos -> pos.getX() < 16));
        assertEquals(0L, matcher.available(pos -> pos.getX() >= 16));
        assertEquals(11L, matcher.available(pos -> true));
        var independent = matcher.selected(8L);
        assertSame(independent, matcher.selected(10L)); // a matched child alone cannot change a selection
        assertEquals(Set.of("other"), independent.active());
    }

    @Test void replacementRemovalRotationAndOriginChangesInvalidateTheSnapshot() {
        var machine = ResourceLocation.parse(ID);
        var matcher = new ExtraAttachments.Matcher();
        var base = base();
        ExtraAttachments.replace(ID, FIXTURE);
        long version = ExtraAttachments.revision();
        assertTrue(matcher.prepare(machine, base, Direction.SOUTH, Direction.SOUTH, BlockPos.ZERO));
        var first = matcher.selected(11);
        var firstIds = matcher.modifierIds();
        assertTrue(matcher.prepare(machine, base, Direction.SOUTH, Direction.SOUTH, BlockPos.ZERO));
        assertSame(first, matcher.selected(11));
        assertThrows(IllegalArgumentException.class, () -> ExtraAttachments.replace(ID, FIXTURE.replace("main", "missing")));
        assertEquals(version, ExtraAttachments.revision());
        assertTrue(matcher.current(machine));
        ExtraAttachments.replace(ID, FIXTURE.replace("other", "independent"));
        assertFalse(matcher.current(machine));
        matcher.prepare(machine, base, Direction.SOUTH, Direction.SOUTH, BlockPos.ZERO);
        var second = matcher.selected(11);
        assertNotSame(first, second);
        assertTrue(second.active().contains("independent"));
        // The native identity compares patterns by value. A rename still changes modifier IDs.
        assertEquals(first.pattern(), second.pattern());
        assertNotEquals(first.active(), second.active());
        assertNotEquals(firstIds, matcher.modifierIds());
        assertTrue(matcher.modifierIds().contains(ResourceLocation.parse("mmcr_extra:attachment/independent")));
        assertTrue(second.pattern().pattern().containsKey(matcher.additions().getFirst()));
        matcher.prepare(machine, base, Direction.UP, Direction.NORTH, BlockPos.ZERO);
        var third = matcher.selected(11);
        assertNotSame(second, third);
        matcher.prepare(machine, base, Direction.UP, Direction.EAST, BlockPos.ZERO);
        var fourth = matcher.selected(11);
        assertNotSame(third, fourth);
        matcher.prepare(machine, base, Direction.UP, Direction.EAST, new BlockPos(-1, 0, -1));
        var moved = matcher.selected(11);
        assertNotSame(fourth, moved);
        matcher.prepare(machine, base(), Direction.UP, Direction.EAST, new BlockPos(-1, 0, -1));
        assertNotSame(moved, matcher.selected(11));
        ExtraAttachments.clear(ID);
        assertFalse(matcher.current(machine));
        assertFalse(matcher.prepare(machine, base, Direction.SOUTH, Direction.SOUTH, BlockPos.ZERO));
    }

    @Test void denseAttachmentOnLargeBaseScansOnlyTheExpansionForCounts() {
        var cells = new LinkedHashMap<BlockPos,BlockPredicate>();
        var stone = new BlockPredicate.OfBlock(Blocks.STONE);
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) for (int y = 1; y <= 8; y++)
            cells.put(new BlockPos(x, -y, z), stone);
        var json = new StringJoiner(",", """
                [{"id":"dense","blocks":[
                """, "]}]");
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 16; y++)
            json.add("""
                    {"x":%d,"y":%d,"z":%d,"block":"minecraft:stone"}
                    """.formatted(x,y,z));
        ExtraAttachments.replace(ID, json.toString());
        var id = ResourceLocation.parse(ID);
        var base = new BlockArray(cells);
        var matcher = new ExtraAttachments.Matcher();
        matcher.prepare(id, base, Direction.SOUTH, Direction.SOUTH, BlockPos.ZERO);
        var probes = new AtomicInteger();
        assertEquals(1, matcher.available(p -> { probes.incrementAndGet(); return true; }));
        assertEquals(1, probes.get());
        var selected = matcher.selected(1);
        assertEquals(4096, matcher.additions().size());
        assertEquals(12288, selected.pattern().pattern().size());
        for (int i = 0; i < 200; i++) assertSame(selected, matcher.selected(1));
        assertSame(base, matcher.selected(0).pattern());
    }

    @Test void compilationUsesTheNativeRotatedShapeAndPreservesOtherFacings() {
        var id = ResourceLocation.parse(ID);
        var base = base();
        Machine machine = new Machine() {
            public ResourceLocation registryName() { return id; }
            public BlockArray pattern() { return base; }
            public MachineControllerSpec controller() { return MachineControllerSpec.defaultsFor(id); }
        };
        var nativePattern = MachinePatternCompiler.compileStages(machine, Map.of()).getFirst();
        ExtraAttachments.replace(ID, FIXTURE);
        var matcher = new ExtraAttachments.Matcher();
        for (var facing : Direction.values()) {
            matcher.prepare(id, base, facing, Direction.EAST, BlockPos.ZERO);
            var result = matcher.selected(11);
            var compiled = ExtraAttachments.compiled(nativePattern, result.pattern(), facing);
            assertSame(result.pattern(), compiled.rotatedPattern(facing));
            assertSame(machine, compiled.machine());
            assertEquals(nativePattern.stageNumber(), compiled.stageNumber());
            for (var pos : result.pattern().pattern().keySet())
                assertTrue(compiled.boundingBox(facing).isInside(pos));
            for (var other : Direction.Plane.HORIZONTAL) if (other != facing)
                assertSame(nativePattern.rotatedPattern(other), compiled.rotatedPattern(other));
        }
    }

    @Test void fixedPhaseCoversAllTwentyTicksAndDistributesAGridOfControllers() {
        int[] slots = new int[20];
        for (int x = -32; x < 32; x++) for (int z = -32; z < 32; z++) {
            var pos = new BlockPos(x * 16, 64, z * 16);
            int phase = ExtraAttachments.phase(pos, 357);
            assertTrue(phase >= 0 && phase < slots.length);
            assertEquals(phase, ExtraAttachments.phase(pos, 357));
            slots[phase]++;
        }
        for (int count : slots) assertTrue(count > 70 && count < 400, Arrays.toString(slots));
    }

    @Test void compiledMasksMatchReferenceAcrossDependencyOrdersConflictsAndBit63() {
        var random = new Random(0x2626L);
        for (int count : new int[]{1, 2, 8, 17, 63, 64}) for (int seed = 0; seed < 10; seed++) {
            var names = new ArrayList<String>();
            for (int i = 0; i < count; i++) names.add("part_" + i);
            Collections.shuffle(names, random);
            var requires = new LinkedHashMap<String,Set<String>>();
            var excludes = new LinkedHashMap<String,Set<String>>();
            for (String name : names) {
                int i = Integer.parseInt(name.substring(5));
                var deps = new HashSet<String>();
                deps.add("main");
                if (i != 0 && random.nextBoolean()) deps.add("part_" + random.nextInt(i));
                if (i > 1 && random.nextBoolean()) deps.add("part_" + random.nextInt(i));
                requires.put(name, deps);
                excludes.put(name, switch (random.nextInt(7)) {
                    case 0 -> Set.of("main");
                    case 1, 2 -> Set.of(names.get(random.nextInt(count)));
                    default -> Set.of();
                });
            }
            AttachmentGraph.validate(requires, excludes);
            var graph = new AttachmentGraph.Compiled(requires, excludes);
            for (int i = 0; i < 50; i++) {
                long raw = i == 0 ? -1L : i == 1 ? Long.MIN_VALUE : random.nextLong();
                long mask = raw & (-1L >>> (64 - count));
                var present = new HashSet<String>();
                for (int k = 0; k < count; k++) if ((mask & 1L << k) != 0) present.add(names.get(k));
                var expected = AttachmentGraph.resolve(present, requires, excludes);
                long actual = graph.resolve(mask);
                for (int k = 0; k < count; k++) assertEquals(expected.contains(names.get(k)), (actual & 1L << k) != 0);
            }
        }
    }
}
