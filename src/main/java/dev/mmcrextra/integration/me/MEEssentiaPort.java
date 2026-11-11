package dev.mmcrextra.integration.me;
import dev.mmcrextra.integration.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.state.BlockState;
import appeng.api.stacks.GenericStack;
import java.util.Objects;
import com.leclowndu93150.thaumaturge.api.essentia.*;
public final class MEEssentiaPort extends MECorePortEntity implements IEssentiaConduit {
 private final com.leclowndu93150.thaumaturge.content.essentia.reservoir.BlockEntityEssentiaReservoir conduit;
 public MEEssentiaPort(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);conduit=new com.leclowndu93150.thaumaturge.content.essentia.reservoir.BlockEntityEssentiaReservoir(p,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("thaumaturge:essentia_reservoir")).defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,facing()));}
 @Override public void onLoad(){super.onLoad();conduit.setLevel(level);}
 private void updateFacing(){conduit.setBlockState(conduit.getBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,facing()));}
 public boolean connectsOn(Direction d){updateFacing();return conduit.connectsOn(d);}
 public boolean receivesOn(Direction d){updateFacing();return !portKind.output&&conduit.receivesOn(d);}
 public boolean releasesOn(Direction d){updateFacing();return portKind.output&&conduit.releasesOn(d);}
 public EssentiaPull pull(Direction d){return receivesOn(d)?conduit.pull(d):EssentiaPull.NONE;}
 public int pullThreshold(){return 24;}
 @Override public int roomFor(Holder<com.leclowndu93150.thaumaturge.api.aspect.IAspect> aspect,Direction side){return receivesOn(side)?(int)move(thaumicenergistics_ce.integration.ae2.AEssentiaKey.of(aspect),Integer.MAX_VALUE,true,true):0;}
 @Override public Holder<com.leclowndu93150.thaumaturge.api.aspect.IAspect> heldAspect(Direction side){if(!releasesOn(side))return null;return storedStacks().stream().map(GenericStack::what).filter(thaumicenergistics_ce.integration.ae2.AEssentiaKey.class::isInstance).map(k->thaumicenergistics_ce.integration.ae2.AEssentiaKeyType.aspectOf(level,k.getId())).filter(Objects::nonNull).findFirst().orElse(null);}
 @Override public int heldAmount(Direction side){var a=heldAspect(side);return a==null?0:(int)amount(thaumicenergistics_ce.integration.ae2.AEssentiaKey.of(a));}
 @Override public int insert(Holder<com.leclowndu93150.thaumaturge.api.aspect.IAspect> a,int n,Direction side,boolean simulate){return receivesOn(side)?(int)move(thaumicenergistics_ce.integration.ae2.AEssentiaKey.of(a),n,true,simulate):0;}
 @Override public int extract(Holder<com.leclowndu93150.thaumaturge.api.aspect.IAspect> a,int n,Direction side,boolean simulate){return releasesOn(side)?(int)move(thaumicenergistics_ce.integration.ae2.AEssentiaKey.of(a),n,false,simulate):0;}
}
