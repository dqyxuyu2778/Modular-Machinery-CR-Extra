package dev.mmcrextra.integration.optional;
import dev.mmcrextra.integration.*;
public final class SpiritusPort extends CorePortEntity {
 public SpiritusPort(net.minecraft.core.BlockPos p,net.minecraft.world.level.block.state.BlockState s,CorePortKind k){super(p,s,k);}
 @Override public String details(){return dev.mmcrextra.integration.spiritus.SpiritusAccess.readings(this);}
}
