package dev.mmcrextra.botania;

import cn.howxu.mmcr.internal.port.IOPortKind;
import cn.howxu.mmcr.internal.port.MachinePort;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import velrondevs.botania.common.entity.ManaBurstEntity;

/** The pool remains a linked port, including the usual dismantling and controller notifications. */
final class RevivedPoolBlock extends Block implements EntityBlock, MachinePort {
    private static final VoxelShape OUTSIDE = box(0,0,0,16,8,16);
    private static final VoxelShape RIM = Shapes.join(OUTSIDE, box(2,2,2,14,8,14), BooleanOp.ONLY_FIRST);
    private final Supplier<? extends BlockEntityType<?>> factory;
    private final IOPortKind port;

    RevivedPoolBlock(IOPortKind port, Properties properties, Supplier<? extends BlockEntityType<?>> factory) {
        super(properties.noOcclusion());
        this.factory = factory;
        this.port = port;
    }
    @Override public IOPortKind kind() { return port; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return factory.get().create(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        if (type != factory.get() || world.isClientSide) return null;
        return (level, pos, block, entity) -> ((RevivedPool)entity).serverTick();
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) { return RIM; }
    @Override protected VoxelShape getInteractionShape(BlockState state, BlockGetter world, BlockPos pos) { return OUTSIDE; }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return ctx instanceof EntityCollisionContext entity && entity.getEntity() instanceof ManaBurstEntity ? OUTSIDE : RIM;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState next, boolean moving) {
        if (!moving && !next.is(this) && !world.isClientSide && world.getBlockEntity(pos) instanceof RevivedPool pool) {
            pool.onBlockRemoved();
        }
        super.onRemove(state, world, pos, next, moving);
    }
}
