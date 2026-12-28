package dev.mmcrextra.api.enchant;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Read-only, server-thread callback. Do not retain the sink, mutate the world or load chunks. */
@FunctionalInterface
public interface StatProvider {
    void contribute(ServerLevel level, BlockPos pos, BlockState state, @Nullable BlockEntity entity, Sink sink);

    interface Sink {
        boolean accepts(ResourceLocation id);
        void add(ResourceLocation id, double contribution);
    }
}
