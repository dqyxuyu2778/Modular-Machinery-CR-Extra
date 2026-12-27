package dev.mmcrextra.mixin;

import cn.howxu.mmcr.internal.multiblock.NetworkInterfaceBindingCoordinator;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 0.2.6 keeps structure claims through chunk unload. Looking up an unloaded
 * controller via Level.getBlockEntity would give the chunk a new ticket on
 * every network heartbeat, even for machines with no network interface.
 * Leave the claim and all live connection checks under MMCR ownership.
 */
@Mixin(value = NetworkInterfaceBindingCoordinator.class, remap = false)
abstract class LoadedControllerMixin {
    @WrapOperation(method = "heartbeat", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private static BlockEntity mmcrExtra$loadedOnly(ServerLevel level, BlockPos pos, Operation<BlockEntity> lookup) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return null;
        // Even a FULL, non-ticking chunk can get a fresh UNKNOWN ticket from a
        // Level lookup each tick. Reuse MMCR's StructureCheckSchedule read path
        // in that boundary state. Still reconcile links on resident controllers.
        return chunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING)
                ? lookup.call(level, pos) : chunk.getBlockEntity(pos);
    }
}
