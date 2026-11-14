package dev.mmcrextra.integration;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.state.BlockState;
/** Native client capability displays need the same authoritative stored data as the server. */
public abstract class NativeStoragePort extends CorePortEntity {
 private boolean pendingSync;
 protected NativeStoragePort(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);}
 @Override protected void changed(){super.changed();pendingSync=true;}
 @Override public void tickCore(){super.tickCore();if(level!=null&&!level.isClientSide&&pendingSync&&level.getGameTime()%5==0){pendingSync=false;level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}}
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
 @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
