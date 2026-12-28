package dev.mmcrextra.integration.client.jei;

import org.junit.jupiter.api.Test;

import static dev.mmcrextra.integration.client.jei.EnchantStatBar.percent;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class EnchantStatBarTest {
    @Test void signedAndNativeScales() {
        assertEquals(67.5F, percent(35, -100, 100));
        assertEquals(72.5F, percent(45, -100, 100));
        assertEquals(49.5F, percent(-1, -100, 100));
        assertEquals(20F, percent(20, 0, 100));
        assertEquals(0F, percent(-200, -100, 100));
        assertEquals(100F, percent(200, -100, 100));
    }

    @Test void pastelLabelOnGrayUsesADarkerShadeOfTheSameTint() {
        assertEquals(0x535d3c, EnchantStatBar.labelOnGray(0xa6bb78));
        assertEquals(0x734a6c, EnchantStatBar.labelOnGray(0xe795d9));
        assertEquals(0x7f7f7f, EnchantStatBar.labelOnGray(0xffffff));
        assertEquals(0xa855f7, EnchantStatBar.labelOnGray(0xa855f7));
        assertEquals(0x1c9eb2, EnchantStatBar.labelOnGray(0x1c9eb2));
    }

    @Test void finiteExtremeAndConstantScales() {
        assertEquals(50F, percent(0, -Double.MAX_VALUE, Double.MAX_VALUE));
        assertEquals(100F, percent(5, 5, 5));
    }
}
