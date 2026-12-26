package dev.mmcrextra.factory;

/** Max-min allocation in native candidate order. Earlier lanes take indivisible remainders.
 * Reprice the unsubmitted suffix against the live budget after each debit.
 */
public final class FairShare {
    private FairShare() {}

    public static long next(long[] demand, int from, long budget) {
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
}
