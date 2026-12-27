package dev.mmcrextra.integration.dragon;

import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BreathWindowTest {
    @Test void aControllerTickBeforeThePortMustNotExtendTheContact() {
        var window = new BreathWindow();
        assertTrue(window.contact("test", 40));
        assertTrue(window.live("test", 40));
        assertTrue(window.live("test", 41));
        assertFalse(window.live("test", 42));
        assertFalse(window.live("other", 40));
        assertFalse(window.live("test", 39));
        assertEquals(Set.of("test"), window.snapshot());
        assertTrue(window.expire(42, Set.of("test")));
        assertTrue(window.snapshot().isEmpty());
        assertFalse(window.expire(42, Set.of("test")));
    }

    @Test void refreshAndUnloadKeepThePlannerSnapshotAndLiveRecheckSeparate() {
        var window = new BreathWindow();
        assertTrue(window.contact("fire", 100));
        assertFalse(window.contact("fire", 101));
        assertTrue(window.live("fire", 102));
        assertTrue(window.contact("ice", 102));
        var previous = window.snapshot();
        assertTrue(window.expire(102, Set.of("ice")));
        assertEquals(Set.of("fire", "ice"), previous);
        assertFalse(window.live("fire", 102));
        assertTrue(window.live("ice", 102));
        window.clear();
        assertTrue(window.snapshot().isEmpty());
        assertFalse(window.live("ice", 102));
    }
}
