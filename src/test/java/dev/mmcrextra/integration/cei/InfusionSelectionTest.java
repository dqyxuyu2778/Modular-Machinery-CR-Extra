package dev.mmcrextra.integration.cei;

import dev.mmcrextra.api.enchant.IndustrialEnchanting;
import dev.mmcrextra.api.enchant.StatRange;
import dev.mmcrextra.api.enchant.StatRequirements;
import dev.mmcrextra.api.enchant.StatSnapshot;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InfusionSelectionTest {
    private static final ResourceLocation FIELD = IndustrialEnchanting.ETERNA;
    private static final ResourceLocation FIRST = ResourceLocation.parse("test:first");
    private static final ResourceLocation SECOND = ResourceLocation.parse("test:second");
    private static final StatRequirements LOW = rule(35d, 45d);
    private static final StatRequirements HIGH = rule(50d, null);

    private static StatRequirements rule(Double min, Double max) {
        return new StatRequirements(Map.of(FIELD, new StatRange(min, max)));
    }

    private static StatSnapshot read(double value) {
        return new StatSnapshot(true, Map.of(FIELD, value));
    }

    @Test void sameInputVisitsAnotherEligibleRecipeAndOnlyDisplaysThatOne() {
        var state = new InfusionSelection();
        assertFalse(state.candidate(FIRST, LOW, read(55)));
        assertTrue(state.candidate(SECOND, HIGH, read(55)));
        assertTrue(state.selected(SECOND, true, true, 2));
        assertEquals(SECOND, state.indicated());
        assertTrue(state.stillCurrent(SECOND, true, 2));
        assertFalse(state.stillCurrent(FIRST, true, 2));
        assertFalse(state.selected(SECOND, true, true, 2));
    }

    @Test void changedEnvironmentBlocksPaymentAndContinuationUntilMatchedAgain() {
        var state = new InfusionSelection();
        assertTrue(state.candidate(FIRST, LOW, read(35)));
        state.selected(FIRST, true, true, 3);
        assertTrue(LOW.matches(read(45)));
        assertFalse(LOW.matches(read(45.001)));
        assertFalse(state.candidate(FIRST, LOW, read(45.001)));
        assertFalse(state.candidate(SECOND, HIGH, read(45.001)));
        state.selected(null, false, false, 3);
        assertEquals(FIRST, state.indicated());
        assertTrue(state.selected(null, false, false, 3));
        assertNull(state.indicated());
    }

    @Test void protectedJobMayNotPayAfterReloadEvenWhenRequirementRemoved() {
        var state = new InfusionSelection();
        state.selected(FIRST, true, true, 15);
        assertFalse(state.stillCurrent(FIRST, false, 16));
        assertFalse(state.stillCurrent(FIRST, true, 16));
        state.selected(FIRST, false, false, 16);
        assertTrue(state.stillCurrent(FIRST, false, 17));
        assertFalse(state.stillCurrent(FIRST, true, 17));
        assertTrue(StatRequirements.EMPTY.matches(StatSnapshot.EMPTY));
    }

    @Test void unsupportedZeroAndNegativeBoundsStayStrictInTheIndustrialPath() {
        var state = new InfusionSelection();
        assertFalse(state.candidate(FIRST, rule(0d, 0d), new StatSnapshot(true, Map.of())));
        assertFalse(state.candidate(FIRST, rule(-2d, 3d), StatSnapshot.EMPTY));
        assertTrue(state.candidate(FIRST, rule(0d, 0d), read(0)));
        assertTrue(state.candidate(FIRST, rule(null, -10d), read(-10)));
        assertFalse(state.candidate(FIRST, rule(null, -10d), read(-9.99)));
    }
}
