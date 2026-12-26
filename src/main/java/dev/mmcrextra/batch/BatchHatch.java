package dev.mmcrextra.batch;
import dev.mmcrextra.integration.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.chat.Component;
import java.util.List;
public final class BatchHatch extends CorePortEntity {
 private volatile int maxTime=600;
 public BatchHatch(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);}
 @Override public long storedAmount(){return maxTime;}
 public int maxTime(){return maxTime;}
 public void changeTime(int delta){int next=(int)Math.clamp((long)maxTime+delta,1,BatchMath.MAX_TIME);if(maxTime!=next){maxTime=next;signalChanged();}}
 @Override public void tickCore(){} // No resource polling or synthetic network/formation state.
 @Override public List<Component> displayLines(){return List.of(Component.translatable("gui.mmcr_extra.batch_time",maxTime),Component.translatable("gui.mmcr_extra.batch_factor_limit",BatchMath.MAX_FACTOR));}
 @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider r){super.saveAdditional(t,r);t.putInt("MaxBatchTime",maxTime);}
 @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider r){super.loadAdditional(t,r);maxTime=t.contains("MaxBatchTime")?Math.clamp(t.getInt("MaxBatchTime"),1,BatchMath.MAX_TIME):600;}
}
