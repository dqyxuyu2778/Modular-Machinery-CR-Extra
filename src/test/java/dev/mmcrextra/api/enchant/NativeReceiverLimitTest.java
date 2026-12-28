package dev.mmcrextra.api.enchant;

import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static dev.mmcrextra.api.enchant.IndustrialEnchanting.*;
import static dev.mmcrextra.api.enchant.ReceiverPolicy.Mode.*;
import static org.junit.jupiter.api.Assertions.*;

final class NativeReceiverLimitTest {
    private static final ResourceLocation OTHER = ResourceLocation.parse("test:industrial");

    @Test void nativeLimitNeverWidensTheCurrentReceiver() {
        for (var mode : ReceiverPolicy.Mode.values()) {
            for (var attrs : java.util.List.of(Set.of(OTHER), Set.of(ETERNA, OTHER), Set.of(QUANTA, ARCANA))) {
                var current = ReceiverPolicy.of(mode, attrs);
                var limited = current.nativeOnly();
                for (var key : NATIVE.keySet()) assertEquals(current.allows(key), limited.allows(key));
                assertFalse(limited.allows(OTHER));
                assertFalse(limited.permitsCustom());
                assertSame(limited, limited.nativeOnly());
            }
        }
        assertTrue(ReceiverPolicy.ALL.permitsCustom());
        assertTrue(ReceiverPolicy.of(WHITELIST, Set.of(OTHER)).permitsCustom());
    }

    @Test void finalBoundaryRetainsRulesAndRejectsNewStatsEvenAfterAllOverride() {
        var rule = new ReceiverPolicy.Rule(2d, 10d, 35d, false, false, BlockSelector.ANY);
        var source = new ReceiverPolicy(ALL, Set.of(), BlockSelector.ANY, Map.of(ETERNA, rule));
        var limited = source.nativeOnly();
        assertSame(rule, limited.rule(ETERNA));
        assertSame(source.sources(), limited.sources());
        assertFalse(limited.allows(OTHER));
        assertTrue(limited.allows(QUANTA));
        assertTrue(source.allows(OTHER));
        assertFalse(ReceiverPolicy.ALL.nativeOnly().allows(OTHER));
    }
}
