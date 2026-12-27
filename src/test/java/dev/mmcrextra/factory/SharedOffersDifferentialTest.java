package dev.mmcrextra.factory;

import java.util.Arrays;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Arithmetic regression against the pre-refactor implementation plus an independent small oracle. */
class SharedOffersDifferentialTest {
    static long legacy(long[] demand, int from, long budget) {
        if (budget <= 0 || from < 0 || from >= demand.length || demand[from] <= 0) return 0;
        long limit = Math.min(budget, demand[from]);
        if (from + 1 == demand.length) return limit;
        // The first lane can take k when every other lane can receive min(k - 1, demand).
        long low = 1, high = limit;
        while (low < high) {
            long mid = low + ((high - low + 1) >>> 1);
            long left = budget - mid;
            for (int i = from + 1; i < demand.length && left >= 0; i++) {
                left -= Math.max(0L, Math.min(demand[i], mid - 1));
            }
            if (left < 0) high = mid - 1;
            else low = mid;
        }
        return low;
    }


    private static long check(FairShare pass, long[] want, int index, long room) {
        long old = legacy(want, index, room);
        long actual = pass.offer(index, room);
        assertEquals(old, actual, () -> "index=" + index + " room=" + room + " " + Arrays.toString(want));
        assertTrue(actual >= 0 && actual <= Math.max(0, room));
        return actual;
    }

    @Test void exhaustiveRemaindersZerosAndEarlySaturation() {
        for (int code = 0; code < 7776; code++) {
            long[] demand = new long[5];
            int repr = code;
            for (int i = 0; i < demand.length; i++, repr /= 6) demand[i] = repr % 6;
            for (int limit = 0; limit <= 26; limit++) {
                var pass = new FairShare(demand);
                long[] oracle = new long[demand.length];
                int remaining = limit;
                while (remaining > 0) {
                    int before = remaining;
                    for (int i = 0; i < demand.length && remaining > 0; i++) {
                        if (oracle[i] < demand[i]) { oracle[i]++; remaining--; }
                    }
                    if (before == remaining) break;
                }
                long room = limit;
                for (int i = 0; i < demand.length; i++) {
                    long actual = check(pass, demand, i, room);
                    assertEquals(oracle[i], actual);
                    room -= actual;
                }
            }
        }
    }

    @Test void highParallelismAndLongExtremes() {
        for (int size : new int[]{1, 2, 3, 16, 64, 256, 1024}) {
            long[] demand = new long[size];
            Arrays.fill(demand, Long.MAX_VALUE);
            for (long limit : new long[]{0, 1, 8, 64, 4096, Integer.MAX_VALUE, Long.MAX_VALUE - 2, Long.MAX_VALUE}) {
                var pass = new FairShare(demand);
                long room = limit;
                for (int i = 0; i < size; i++) {
                    long amount = check(pass, demand, i, room);
                    assertEquals(limit / size + (i < limit % size ? 1L : 0L), amount);
                    room -= amount;
                }
                assertEquals(0, room);
            }
        }
    }

    private static long value(SplittableRandom r) {
        return switch (r.nextInt(11)) {
            case 0 -> Long.MAX_VALUE;
            case 1 -> Long.MAX_VALUE - r.nextInt(256);
            case 2 -> Integer.MAX_VALUE;
            case 3 -> r.nextLong(Long.MAX_VALUE);
            case 4 -> Long.MIN_VALUE;
            case 5 -> 0L;
            case 6 -> 1L;
            default -> r.nextInt(257);
        };
    }

    @Test void skipsPartialBookingsFailuresRevisitsAndNewRounds() {
        var random = new SplittableRandom(0x4d4d435253484152L);
        for (int trial = 0; trial < 20000; trial++) {
            int size = 1 + random.nextInt(64);
            long[] want = new long[size];
            Arrays.setAll(want, i -> value(random));
            var pass = new FairShare(want);
            long room = value(random);
            check(pass, want, -1, room);
            for (int i = 0; i < size; i++) {
                if (random.nextInt(8) == 0) continue;
                if (random.nextInt(6) == 0) check(pass, want, random.nextInt(size), room);
                if (random.nextInt(5) == 0) room = value(random);
                long offer = check(pass, want, i, room);
                if (room > 0) room -= switch (random.nextInt(5)) {
                    case 0 -> 0; // Native start failed
                    case 1 -> offer / 2; // Cheaper actual start
                    default -> offer;
                };
            }
            check(pass, want, size, room);
            check(pass, want, 0, Long.MAX_VALUE);
            check(new FairShare(want), want, 0, room);
        }
    }

    @Test void equivalentToFreshPricingWhenRoomChangesWithoutAnotherOccupiedSlot() {
        long[] want = {64, 64, 64, 64};
        var pass = new FairShare(want);
        assertEquals(16, check(pass, want, 0, 64));
        assertEquals(22, check(pass, want, 1, 64));
        assertEquals(29, check(pass, want, 2, 57));
        assertEquals(0, check(pass, want, 3, 0));
        assertEquals(64, check(pass, want, 3, 64));
    }
}
