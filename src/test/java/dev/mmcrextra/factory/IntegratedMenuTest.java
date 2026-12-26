package dev.mmcrextra.factory;

import dev.mmcrextra.factory.IntegratedControllers.Mode;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IntegratedMenuTest {
    @Test void virtualSchedulerTracksStructureIncludingLossAndReformation() {
        for (Mode mode : new Mode[]{Mode.DEDICATED, Mode.SHARED}) {
            for (boolean physical : new boolean[]{false, true}) {
                for (boolean formed : new boolean[]{false, true, false, true}) {
                    assertEquals(formed, mode.schedulerPresent(physical, formed), mode::name);
                }
            }
        }
    }

    @Test void physicalSchedulerIsStillManagedByMmcr() {
        for (boolean formed : new boolean[]{false, true}) {
            assertTrue(Mode.EXTERNAL.schedulerPresent(true, formed));
            assertFalse(Mode.EXTERNAL.schedulerPresent(false, formed));
        }
    }
}
