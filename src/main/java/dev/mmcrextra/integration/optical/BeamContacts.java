package dev.mmcrextra.integration.optical;

import java.util.Arrays;
import java.util.StringJoiner;
import java.util.function.Predicate;

/** Ephemeral per-face observations. Source and hatch may tick in either order. */
final class BeamContacts {
    private final BeamReading[] readings = new BeamReading[6];
    private final long[] seen = new long[6];

    boolean touch(int face, BeamReading beam, long tick) {
        seen[face] = tick;
        if (beam.equals(readings[face])) return false;
        readings[face] = beam;
        return true;
    }
    private boolean live(int i, long tick) {
        return readings[i] != null && seen[i] <= tick && seen[i] >= tick - 1;
    }
    boolean lost(int face, long tick) {
        if (readings[face] == null || seen[face] == tick) return false;
        readings[face] = null;
        return true;
    }
    boolean expire(long tick) {
        boolean changed = false;
        for (int i=0; i<6; i++) if (readings[i] != null && !live(i,tick)) {
            readings[i] = null;
            changed = true;
        }
        return changed;
    }
    boolean any(long tick, Predicate<BeamReading> predicate) {
        for (int i=0; i<6; i++) if (live(i, tick) && predicate.test(readings[i])) return true;
        return false;
    }
    String encode(long tick) {
        var out = new StringJoiner(";");
        for (int i=0; i<6; i++) if (live(i,tick)) out.add(readings[i].encode());
        return out.toString();
    }
    void clear() { Arrays.fill(readings, null); }
}
