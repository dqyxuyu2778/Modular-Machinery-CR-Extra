package dev.mmcrextra.integration.optional;
import dev.mmcrextra.integration.*;
public final class SpellPort extends CorePortEntity {
 public SpellPort(net.minecraft.core.BlockPos p,net.minecraft.world.level.block.state.BlockState s,CorePortKind k){super(p,s,k);casting=new SpellPortCasting(this);}
 
}
