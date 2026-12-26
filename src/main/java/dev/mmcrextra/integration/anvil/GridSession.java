package dev.mmcrextra.integration.anvil;

import cn.howxu.mmcr.api.capability.plan.LaneReservations;
import cn.howxu.mmcr.api.capability.plan.PlanningReservations;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Ownership is a native MMCR lane plus the original index in its effective recipe. */
final class GridSession implements LaneReservations.Holding {
    private final Map<Integer, Load> active = new HashMap<>();
    private boolean cancelled;

    record Load(GridSession session, int index, GridNode node, int kw) {}

    // MMCR forks this state for alternate parallel counts. Two hatches can see the SAME grid.
    private static final PlanningReservations.StateKey<Map<Object, Integer>> BUDGET =
            new PlanningReservations.StateKey<>() {
                @Override public Map<Object, Integer> create() { return new IdentityHashMap<>(); }
                @Override public Map<Object, Integer> copy(Map<Object, Integer> s) { return new IdentityHashMap<>(s); }
            };

    // One requirement must fit one grid. Additional requirements can be directed by MMCR tags.
    record Choice(GridNode node, Object network, int room, int credit) {
        boolean reserve(int kw, PlanningReservations branch) {
            if (kw < 1 || kw > room) return false;
            branch.state(BUDGET).merge(network, kw - credit, Math::addExact);
            return true;
        }
    }

    static Choice choose(List<GridNode> nodes, GridSession owner, int index, PlanningReservations branch) {
        if (owner != null && owner.cancelled) return null;
        var old = owner == null ? null : owner.active.get(index);
        var used = branch.state(BUDGET);
        Choice best = null;
        for (var node : nodes) {
            Object network = node.network();
            if (network == null) continue;
            int credit = old != null && old.node == node ? old.kw : 0;
            long room = (long) node.remaining() + credit - used.getOrDefault(network, 0);
            if (room <= 0) continue;
            // Never move a running job to a bus with more free capacity every tick.
            if (best == null || room > best.room || credit != 0) {
                best = new Choice(node, network, (int) Math.min(Integer.MAX_VALUE, room), credit);
            }
            if (credit != 0) break;
        }
        return best;
    }

    boolean apply(int index, Choice choice, int kw) {
        GridNode node = choice.node();
        if (cancelled || kw <= 0 || node.network() != choice.network()) return false;
        Load old = active.get(index);
        int credit = old != null && old.node == node ? old.kw : 0;
        if ((long) node.remaining() + credit < kw || (long) node.demand() - credit + kw > Integer.MAX_VALUE)
            return false;
        if (credit == kw) return true; // native per-tick validation, not a repeated debit
        if (old != null) release(old);
        if (cancelled || node.network() != choice.network() || node.remaining() < kw) return false;

        Load load = new Load(this, index, node, kw);
        active.put(index, load);
        try {
            node.attach(load);
            if (!cancelled && active.get(index) == load && node.network() == choice.network() && node.remaining() >= 0)
                return true;
            release(load);
            return false;
        } catch (RuntimeException | Error ex) {
            release(load);
            throw ex;
        }
    }

    void release(Load load) {
        if (active.get(load.index) == load) {
            active.remove(load.index);
            load.node.detach(load);
        }
    }

    @Override public void releaseOutputs() {} // no output contribution
    @Override public void releaseAll() { for (var load : List.copyOf(active.values())) release(load); }
    @Override public void onRecipeFinished() { releaseAll(); }
    @Override public void cancel() { cancelled = true; releaseAll(); }
}
