package dev.mmcrextra.integration.optional;
import dev.mmcrextra.integration.*;
public final class RadiationPort extends CorePortEntity {
 public RadiationPort(net.minecraft.core.BlockPos p,net.minecraft.world.level.block.state.BlockState s,CorePortKind k){super(p,s,k);}
 @Override public void refreshSensors(){if(level instanceof net.minecraft.server.level.ServerLevel l){var source=com.nred.nuclearcraft.radiation.RadiationHelper.getRadiationSource(l.getChunkAt(worldPosition));double value=source==null?0:source.getRadiationLevel();if(Double.compare(value,radiation)!=0){radiation=value;signalChanged();}}}
}
