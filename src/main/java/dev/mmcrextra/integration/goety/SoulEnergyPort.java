package dev.mmcrextra.integration.goety;
import dev.mmcrextra.integration.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.Polarice3.Goety.common.blocks.entities.CursedCageBlockEntity;
import com.Polarice3.Goety.common.blocks.ModBlocks;
/** Uses the same below-altar cursed cage and native soul debit as Goety's dark altar. */
public final class SoulEnergyPort extends CorePortEntity {
 public SoulEnergyPort(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);}
 public CursedCageBlockEntity cage(){if(level==null||!level.getBlockState(worldPosition.below()).is(ModBlocks.CURSED_CAGE_BLOCK.get()))return null;return level.getBlockEntity(worldPosition.below()) instanceof CursedCageBlockEntity c&&!c.getItem().isEmpty()?c:null;}
 public Object supplyIdentity(){var c=cage();if(c==null)return this;var owner=c.getOwner();return owner!=null?owner:c;}
 @Override public long storedAmount(){var c=cage();return c==null?0:Math.max(0,c.getSouls());}
 private long lastSouls=Long.MIN_VALUE;
 @Override public void refreshSensors(){
  long current=storedAmount();
  if(lastSouls!=current){lastSouls=current;signalChanged();}
 }
 public boolean consume(long n){var c=cage();if(n<=0||n>Integer.MAX_VALUE||c==null||c.getSouls()<n)return false;c.decreaseSouls((int)n);changed();return true;}
 @Override public String details(){return cage()==null?"missing":"connected";}
}
