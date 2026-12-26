package dev.mmcrextra.integration.anvil;

import dev.mmcrextra.integration.CorePortEntity;
import dev.mmcrextra.integration.CorePortKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Keep AnvilCraft descriptors out of common classes when the optional mod is absent. */
public final class AnvilPortFactory {
    private AnvilPortFactory() {}
    public static CorePortEntity create(BlockPos pos, BlockState state, CorePortKind kind) {
        return new AnvilPort(pos, state, kind);
    }
}
