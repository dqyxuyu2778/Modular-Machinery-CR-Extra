package dev.mmcrextra.integration.dragon;

import java.util.*;

/** Only actual contacts on this server tick (or the previous tick for entity/BE order).
 * No fuel balance can survive a save, pause or unload. */
final class BreathWindow {
    private final Map<String, Long> latest = new HashMap<>();
    private volatile Set<String> live = Set.of();

    boolean contact(String species, long tick) {
        if (latest.put(species, tick) != null) return false;
        live = Set.copyOf(latest.keySet());
        return true;
    }

    // Owner thread only. A controller may validate before the port gets its own tick.
    boolean live(String species, long now) {
        Long last = latest.get(species);
        return last != null && current(last, now);
    }

    private static boolean current(long last, long now) {
        return now == last || (now > last && now - last == 1L);
    }

    boolean expire(long now, Set<String> allowed) {
        if (!latest.entrySet().removeIf(e -> !allowed.contains(e.getKey())
                || !current(e.getValue(), now))) return false;
        live = Set.copyOf(latest.keySet());
        return true;
    }

    Set<String> snapshot() { return live; }
    void clear() { latest.clear(); live = Set.of(); }
}
