package dev.mmcrextra.factory;

/**
 * Max-min allocation in MMCR candidate order, with indivisible units assigned to earlier lanes.
 * Only immutable demands from one planning pass are shared. The caller always supplies live room.
 */
public final class FairShare {
    private final long[] demand;
    private int next = -1;
    private long expectedRoom;
    private long level;
    private int remainder;

    FairShare(long[] demand) {
        this.demand = demand;
    }

    public static long next(long[] demand, int from, long budget) {
        return new FairShare(demand).offer(from, budget);
    }

    long offer(int from, long room) {
        if (room <= 0 || from < 0 || from >= demand.length) return 0;
        long want = demand[from];
        // The undistributed suffix is valid only if the last offer was fully booked.
        // A skipped candidate, failed quote, partial booking or other debit reprices it.
        if (from != next || room != expectedRoom) {
            if (want <= 0) return 0;
            if (want == 1 || room == 1) return 1;
            if (from + 1 == demand.length) return Math.min(room, want);
            price(from, room);
        }
        long take = Math.max(0L, Math.min(want, level));
        if (remainder > 0 && want > level) {
            take++;
            remainder--;
        }
        next = from + 1;
        expectedRoom = room - take;
        return take;
    }

    private void price(int from, long room) {
        long lowest = Long.MAX_VALUE;
        int count = 0;
        for (int i = from; i < demand.length; i++) {
            long want = demand[i];
            if (want > 0) {
                count++;
                lowest = Math.min(lowest, want);
            }
        }
        while (count > 0) {
            long share = room / count;
            if (share < lowest || (share == lowest && room % count == 0)) {
                level = share;
                remainder = (int) (room % count);
                return;
            }
            // Saturated lanes are paid in full before redistributing the excess.
            // Each payment <= room / count. No sum or product can overflow a long.
            long minimum = Long.MAX_VALUE;
            int remaining = 0;
            for (int i = from; i < demand.length; i++) {
                long want = demand[i];
                if (want < lowest) continue;
                if (want <= share) room -= want;
                else {
                    remaining++;
                    minimum = Math.min(minimum, want);
                }
            }
            count = remaining;
            lowest = minimum;
        }
        level = Long.MAX_VALUE;
        remainder = 0;
    }
}
