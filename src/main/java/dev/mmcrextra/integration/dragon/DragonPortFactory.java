package dev.mmcrextra.integration.dragon;

import dev.mmcrextra.integration.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Keep the optional API out of the common registry's verification paths. */
public final class DragonPortFactory {
    private DragonPortFactory() {}
    public static CorePortEntity create(BlockPos p, BlockState s, CorePortKind k) {
        return new DragonBreathPort(p,s,k);
    }
}
