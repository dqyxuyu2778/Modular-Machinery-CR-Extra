package dev.mmcrextra.factory;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FairShareTest {
    private static long[] allocate(long budget, long... demand) {
        long[] assigned = new long[demand.length];
        for (int i = 0; i < demand.length; i++) {
            long next = FairShare.next(demand, i, budget);
            assertTrue(next >= 0 && next <= demand[i] && next <= budget);
            assigned[i] = next;
            budget -= next;
        }
        return assigned;
    }

    @Test void balancesBothSparseAndFullBatches() {
        assertArrayEquals(new long[]{64}, allocate(64, 128));
        assertArrayEquals(new long[]{32,32}, allocate(64, 64,64));
        assertArrayEquals(new long[]{22,21,21}, allocate(64, 64,64,64));
        assertArrayEquals(new long[]{2,31,31}, allocate(64, 2,64,64));
        assertArrayEquals(new long[]{31,31,2}, allocate(64, 64,64,2));
        assertArrayEquals(new long[]{1,18,18,17,10}, allocate(64, 1,70,55,23,10));
        long[] sixteen = new long[16];
        java.util.Arrays.fill(sixteen, 320);
        assertTrue(java.util.Arrays.stream(allocate(64, sixteen)).allMatch(value -> value == 4));
        assertArrayEquals(new long[]{1,1,0,0}, allocate(2, 8,8,11,17));
        assertArrayEquals(new long[]{1,0,1}, allocate(64, 1,0,1));
    }

    @Test void identicalToOneAtATimeRoundRobinAcrossRandomInventories() {
        Random random = new Random(0x4d4d4352L);
        for (int iteration = 0; iteration < 10000; iteration++) {
            int room = random.nextInt(65);
            long[] want = random.longs(1 + random.nextInt(16), 0, 88).toArray();
            long[] result = allocate(room, want);
            long[] oracle = new long[want.length];
            while (room > 0) {
                int start = room;
                for (int j = 0; j < want.length && room > 0; j++) {
                    if (want[j] > oracle[j]) { oracle[j]++; room--; }
                }
                if (start == room) break;
            }
            assertArrayEquals(oracle, result);
        }
    }

    @Test void laneClaimsIncludePendingPaymentsAndPausedWorkButNeverOtherFurnaces() {
        long[] slots = {32,16,0};
        var furnace = List.<FactoryBudget.Claim>of(() -> slots[0], () -> slots[1], () -> slots[2]);
        assertEquals(16, FactoryBudget.unclaimed(64, furnace));
        assertEquals(64, FactoryBudget.unclaimed(64, List.of()));
        slots[2] = 16;
        assertEquals(0, FactoryBudget.unclaimed(64, furnace));
        slots[0] = 0;
        assertEquals(32, FactoryBudget.unclaimed(64, furnace));
        slots[0] = Long.MAX_VALUE;
        assertEquals(0, FactoryBudget.unclaimed(64, furnace));
    }

    @Test void onlyActualQuotedAmountIsUnavailableForLaterMatches() {
        long[] demand = {64,64,64};
        assertEquals(22, FairShare.next(demand,0,64));
        assertEquals(32, FairShare.next(demand,1,64)); // first start failed
        assertEquals(30, FairShare.next(demand,1,59)); // first start only booked 5
        assertEquals(0, FairShare.next(demand,2,0));
        assertEquals(0, FairShare.next(demand,3,64));
        assertEquals(Long.MAX_VALUE, FairShare.next(new long[]{Long.MAX_VALUE},0,Long.MAX_VALUE));
    }
}
