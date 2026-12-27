package dev.mmcrextra.integration.apotheosis;

import cn.howxu.mmcr.internal.runtime.StructureSnapshot;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApotheosisTotalsTest {
    private static int reference(BigDecimal sum) {
        return sum.max(BigDecimal.ZERO).min(BigDecimal.valueOf(100))
                .setScale(1, RoundingMode.HALF_UP).movePointRight(1).intValueExact();
    }

    private static StructureSnapshot structure(long version, boolean dirty) {
        return new StructureSnapshot(null, null, null, null, null, null, 1, true, version,
                null, null, null, dirty, true, java.util.Set.of());
    }

    @Test void sameTickPreflightSharesOnlyItsOwnControllerAndReservationPass() {
        var reading = new ApotheosisStats.Reading(true, 12, 67, 100);
        var first = new ApotheosisStats.Cached(10, 3, reading);
        var second = new ApotheosisStats.Cached(10, 3, reading);
        var reservations = new cn.howxu.mmcr.api.capability.plan.PlanningReservations();
        var key = ApotheosisStats.Check.KEY;
        var before = reservations.state(key);
        assertFalse(before.reuse(first, 1)); // warmed by GUI or planning
        before.remember(first);
        assertTrue(before.reuse(first, 2));
        assertFalse(before.reuse(second, 3)); // distinct controller despite equal data
        before.remember(second);
        assertTrue(before.reuse(second, 4));
        assertFalse(reservations.copy().state(key).reuse(second, 5));
        assertFalse(new cn.howxu.mmcr.api.capability.plan.PlanningReservations().state(key).reuse(second, 5));
        assertFalse(before.reuse(second, 4)); // same requirement rechecked
        assertFalse(before.reuse(null, 5));
    }

    @Test void chunkInvalidationBeforeBindingVersionChangesCannotReuseATickReading() {
        var cached = new ApotheosisStats.Cached(30, 7, new ApotheosisStats.Reading(true, 42, 0, 0));
        assertTrue(cached.matches(30, structure(7, false)));
        assertFalse(cached.matches(30, structure(7, true)));
        assertFalse(cached.matches(30, structure(8, false)));
        assertFalse(cached.matches(31, structure(7, false)));
    }

    @Test void zeroIsValidAndNegativeContributionsAreCombinedBeforeClamping() {
        var total = new ApotheosisStats.Totals();
        assertTrue(total.add(0f, -0f, 0f));
        assertEquals(new ApotheosisStats.Reading(true, 0, 0, 0), total.reading());
        assertTrue(total.add(125f, -2f, Float.MAX_VALUE));
        assertTrue(total.add(-30.05f, 2.05f, -Float.MAX_VALUE));
        assertEquals(new ApotheosisStats.Reading(true, 950, 1, 0), total.reading());
        assertTrue(total.add(150f, -33f, 100f));
        assertEquals(new ApotheosisStats.Reading(true, 1000, 0, 1000), total.reading());
    }

    @Test void halfUpAndAdjacentFloatsRetainNativeDecimalSemantics() {
        for (int i = 0; i < 1000; i++) {
            float midpoint = (i * 10 + 5) / 100f;
            var total = new ApotheosisStats.Totals();
            assertTrue(total.add(Math.nextDown(midpoint), midpoint, Math.nextUp(midpoint)));
            assertEquals(new ApotheosisStats.Reading(true, i, i + 1, i + 1), total.reading());
        }
    }

    @Test void nonfiniteReadingsAreRejectedWithoutPartiallyMutatingTheTotal() {
        var total = new ApotheosisStats.Totals();
        for (float bad : new float[]{Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
            assertFalse(total.add(bad, 1, 2));
            assertFalse(total.add(1, bad, 2));
            assertFalse(total.add(1, 2, bad));
        }
        assertEquals(new ApotheosisStats.Reading(true, 0, 0, 0), total.reading());
    }

    @Test void randomizedDenseAndSparseStructuresAgreeWithTheOriginalDecimalSum() {
        var random = new Random(0xBEEF1234L);
        for (int density : new int[]{0, 1, 10, 100}) {
            var total = new ApotheosisStats.Totals();
            BigDecimal[] sum = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
            var values = new float[3];
            for (int i = 0; i < 16384; i++) {
                for (int stat = 0; stat < 3; stat++) {
                    values[stat] = random.nextInt(100) >= density ? 0f : (random.nextInt(10001) - 5000) / 10000f;
                    sum[stat] = sum[stat].add(new BigDecimal(Float.toString(values[stat])));
                }
                assertTrue(total.add(values[0], values[1], values[2]));
                if ((i & 127) == 127)
                    assertEquals(new ApotheosisStats.Reading(true, reference(sum[0]), reference(sum[1]), reference(sum[2])),
                            total.reading());
            }
        }
    }
}
