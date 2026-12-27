package dev.mmcrextra.integration.me;

import appeng.api.stacks.AEKey;
import dev.mmcrextra.Integrations;
import dev.mmcrextra.integration.CorePortKind;
import net.minecraft.resources.ResourceLocation;

/** AE-only service. Use the exact port registration gates before linking either optional key adapter. */
public final class ResourceKeys {
    // Mod availability is fixed for the lifetime of the loader. Do not initialize while SPI classes load.
    private static final class Enabled {
        static final boolean ESSENTIA = Integrations.enabled(CorePortKind.ME_ESSENTIA_INPUT);
        static final boolean LUMEN = Integrations.enabled(CorePortKind.ME_LUMEN_INPUT);
    }

    static boolean essentia() { return Enabled.ESSENTIA; }
    static boolean lumen() { return Enabled.LUMEN; }

    public static AEKey key(String family, ResourceLocation id) {
        return switch (family) {
            case "essentia" -> essentia() ? EssentiaKeys.key(id) : null;
            case "lumen" -> lumen() ? LumenKeys.key(id) : null;
            default -> null;
        };
    }

    public static boolean matches(String family, AEKey key) {
        return key != null && switch (family) {
            case "essentia" -> essentia() && EssentiaKeys.matches(key);
            case "lumen" -> lumen() && LumenKeys.matches(key);
            default -> false;
        };
    }

    public static boolean supported(AEKey key) {
        return matches("essentia", key) || matches("lumen", key);
    }
}
