package dev.mmcrextra.integration.anvil;

import java.util.HashSet;
import java.util.Set;

/** A physical terminal. One signed reading per electrical network, no energy buffer. */
abstract class GridNode {
    interface Host {
        GridNode gridNode();
    }

    private final Set<GridSession.Load> loads = new HashSet<>();
    private int demand;

    abstract Object network();     // identity only, null while disconnected
    abstract int remaining();      // real network headroom, already net of all committed loads
    abstract void changed();

    final int demand() {
        return demand;
    }

    final void attach(GridSession.Load load) {
        if (loads.add(load)) {
            demand = Math.addExact(demand, load.kw());
            changed();
        }
    }

    final void detach(GridSession.Load load) {
        if (loads.remove(load)) {
            demand -= load.kw();
            changed();
        }
    }

    /** Unload in either order. Never serialize or transfer an in-flight reservation. */
    final void clear() {
        for (var load : Set.copyOf(loads)) load.session().release(load);
    }
}
