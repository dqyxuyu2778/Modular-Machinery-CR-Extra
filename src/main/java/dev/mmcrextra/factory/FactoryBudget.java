package dev.mmcrextra.factory;

import cn.howxu.mmcr.internal.runtime.CraftingRuntime;

/** One view of the native occupied map, including reservations and blocked outputs. */
public interface FactoryBudget {
    interface Claim {
        long mmcrExtra$claim();
    }

    static long unclaimed(long capacity, Iterable<? extends Claim> lanes) {
        long free = capacity;
        for (Claim lane : lanes) {
            long cost = lane.mmcrExtra$claim();
            if (cost >= free) return 0;
            if (cost > 0) free -= cost;
        }
        return Math.max(0L, free);
    }

    static long claim(CraftingRuntime.PreparedStart pending) {
        return pending == null ? 0L : pending.plan().parallelism();
    }

    long mmcrExtra$room();
    long mmcrExtra$limit(long maximum);
    long mmcrExtra$exchangeLimit(long allowance);
}
