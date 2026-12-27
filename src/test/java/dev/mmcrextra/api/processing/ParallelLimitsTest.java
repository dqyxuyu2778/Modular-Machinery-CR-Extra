package dev.mmcrextra.api.processing;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParallelLimitsTest {
    @Test void exactRoutingDoesNotMixHostsOrRecipeIds() {
        var routes = new RecipeRoutes<String>();
        var machine = ResourceLocation.parse("test:mill");
        var recipe = ResourceLocation.parse("test:ore");
        var other = ResourceLocation.parse("test:other");
        routes.register(machine, recipe, "mill");
        routes.register(other, recipe, "other");
        routes.register(machine, other, "other-recipe");
        assertEquals("mill", routes.get(machine, recipe));
        assertEquals("other", routes.get(other, recipe));
        assertEquals("other-recipe", routes.get(machine, other));
        assertNull(routes.get(other, other));
        assertThrows(IllegalArgumentException.class, () -> routes.register(machine, recipe, "duplicate"));
        assertEquals("mill", routes.get(machine, recipe));
    }

    @Test void requestsRemainMonotoneAndShortCircuitOnZero() {
        var calls = new AtomicInteger();
        var limits = ParallelLimits.chainRequests((host, n) -> 5, (host, n) -> {
            calls.incrementAndGet();
            assertTrue(n <= 5);
            return Long.MAX_VALUE;
        });
        assertEquals(5, limits.limit(null, 64));
        assertEquals(2, limits.limit(null, 2));
        var veto = ParallelLimits.chainRequests((host, n) -> -1, limits);
        assertEquals(0, veto.limit(null, 8));
        assertEquals(2, calls.get());
    }

    @Test void postPreparationLimitsOnlyNarrowAndAreRechecked() {
        var stock = new AtomicInteger(5);
        var quote = ParallelLimits.chainQuotes((host, execution, n) -> stock.get(),
                (host, execution, n) -> n > 2 ? 2 : 64);
        assertEquals(2, quote.limit(null, null, 4));
        stock.set(1);
        assertEquals(1, quote.limit(null, null, 4));
        stock.set(0);
        assertEquals(0, quote.limit(null, null, 4));
        assertEquals(0, ParallelLimits.narrow(3, Long.MIN_VALUE));
        assertEquals(3, ParallelLimits.narrow(3, Long.MAX_VALUE));
    }

    @Test void neutralPlanKeepsItsExactSizeOrFailsWithoutSplitting() {
        assertEquals(8, ParallelLimits.request(null, null, 8));
        assertEquals(3, ParallelLimits.quote(null, null, null, 3));
        assertTrue(ParallelLimits.fits(null, null, null, 4, 4));
        assertFalse(ParallelLimits.fits(null, null, null, 4, 3));
        assertFalse(ParallelLimits.fits(null, null, null, 0, 0));
    }
}
