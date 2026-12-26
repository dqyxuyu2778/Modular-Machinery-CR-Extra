package dev.mmcrextra.integration.optional;
import dev.mmcrextra.integration.*;
public final class SpiritusPort extends CorePortEntity {
 public SpiritusPort(net.minecraft.core.BlockPos p,net.minecraft.world.level.block.state.BlockState s,CorePortKind k){super(p,s,k);}
 private static final com.breakinblocks.neovitae.common.datacomponent.SpiritusType[] TYPES =
     com.breakinblocks.neovitae.common.datacomponent.SpiritusType.values();
 private final double[] previous = new double[TYPES.length];
 @Override public void refreshSensors() {
  if (linkedControllerPositions().isEmpty()) return;
  boolean dirty = false;
  for (var type : TYPES) {
   double value = dev.mmcrextra.integration.spiritus.SpiritusAccess.amount(this, type);
   int i = type.ordinal();
   if (Double.compare(value, previous[i]) != 0) { previous[i] = value; dirty = true; }
  }
  if (dirty) signalChanged();
 }
 @Override public String details(){return dev.mmcrextra.integration.spiritus.SpiritusAccess.readings(this);}
}
