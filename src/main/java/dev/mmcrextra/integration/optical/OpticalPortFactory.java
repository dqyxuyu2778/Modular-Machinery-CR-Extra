package dev.mmcrextra.integration.optical;

import dev.mmcrextra.integration.CorePortBlock;
import dev.mmcrextra.integration.CorePortKind;

public final class OpticalPortFactory {
    private OpticalPortFactory() {}
    // Keep the optical interface out of common class descriptors, including the block factory.
    public static CorePortBlock block(CorePortKind kind) { return new OpticalPortBlock(kind); }
}
