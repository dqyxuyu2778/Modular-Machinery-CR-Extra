package dev.mmcrextra.integration.optional;
import dev.mmcrextra.integration.*;
public final class ApotheosisPort extends CorePortEntity {
 public ApotheosisPort(net.minecraft.core.BlockPos p,net.minecraft.world.level.block.state.BlockState s,CorePortKind k){super(p,s,k);}
 private dev.mmcrextra.integration.apotheosis.ApotheosisStats.Reading previous;
 @Override public void refreshSensors() {
  if (linkedControllerPositions().isEmpty()) return;
  var reading = dev.mmcrextra.integration.apotheosis.ApotheosisStats.read(this);
  if (!reading.equals(previous)) { previous = reading; signalChanged(); }
 }
 @Override public String details(){return dev.mmcrextra.integration.apotheosis.ApotheosisStats.read(this).details();}
}
