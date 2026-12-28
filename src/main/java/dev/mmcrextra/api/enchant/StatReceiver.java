package dev.mmcrextra.api.enchant;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** May also be implemented directly by the receiver block or its block entity. */
@FunctionalInterface
public interface StatReceiver {
    ReceiverPolicy receive(ServerLevel level, BlockPos pos, BlockState state,
                           @Nullable BlockEntity entity, ReceiverPolicy configured);
}
