package dev.mmcrextra.integration.optional;
import dev.mmcrextra.integration.*;
public final class ApotheosisPort extends CorePortEntity {
 public ApotheosisPort(net.minecraft.core.BlockPos p,net.minecraft.world.level.block.state.BlockState s,CorePortKind k){super(p,s,k);}
 @Override public String details(){return dev.mmcrextra.integration.apotheosis.ApotheosisStats.read(this).details();}
}
