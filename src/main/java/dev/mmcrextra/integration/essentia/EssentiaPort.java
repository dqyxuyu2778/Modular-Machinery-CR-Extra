package dev.mmcrextra.integration.essentia;
import dev.mmcrextra.integration.*;
import com.leclowndu93150.thaumaturge.api.aspect.*;
import com.leclowndu93150.thaumaturge.api.essentia.*;
import com.leclowndu93150.thaumaturge.content.essentia.reservoir.BlockEntityEssentiaReservoir;
import net.minecraft.core.*;
import net.minecraft.resources.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
public class EssentiaPort extends CorePortEntity implements IEssentiaConduit {
 private final BlockEntityEssentiaReservoir reservoir;
 public EssentiaPort(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);reservoir=new BlockEntityEssentiaReservoir(p,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse("thaumaturge:essentia_reservoir")).defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,facing()));}
 public static Holder<IAspect> aspect(HolderLookup.Provider registry,ResourceLocation id){return registry.lookup(IAspect.REGISTRY_KEY).flatMap(r->r.get(ResourceKey.create(IAspect.REGISTRY_KEY,id))).orElse(null);}
 public static ResourceLocation id(Holder<IAspect> aspect){return aspect.unwrapKey().orElseThrow().location();}
 @Override public void onLoad(){super.onLoad();reservoir.setLevel(level);}
 @Override public boolean acceptsResource(ResourceLocation id){return level!=null&&aspect(level.registryAccess(),id)!=null;}
 @Override public java.util.Map<ResourceLocation,cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact> availability(ResourceLocation family) {
  var facts=new java.util.HashMap<ResourceLocation,cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact>();
  for(var entry:reservoir.contents().entries())facts.put(id(entry.aspect()),new cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact(entry.amount(),0,-entry.amount()));
  facts.put(family,signalFact());
  return facts;
 }
 @Override public long capacity(){return 256;}
 @Override public long storedAmount(){return reservoir.getStoredAmount();}
 @Override public String details(){return reservoir.contents().entries().stream().map(e->com.leclowndu93150.thaumaturge.api.aspect.AspectComponents.trueName(e.aspect()).getString()+": "+e.amount()).collect(java.util.stream.Collectors.joining(";"));}
 @Override public long amount(ResourceLocation id){var a=aspect(level.registryAccess(),id);return a==null?0:reservoir.contents().amountOf(a);}
 private void facingState(){reservoir.setBlockState(reservoir.getBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,facing()));}
 @Override public long move(ResourceLocation id,long amount,boolean insert,boolean simulate){if(amount<=0)return 0;facingState();var a=aspect(level.registryAccess(),id);if(a==null)return 0;int n=(int)Math.min(Integer.MAX_VALUE,amount);if(!insert)n=(int)Math.min(n,amount(id));int moved=insert?reservoir.insert(a,n,facing(),simulate):reservoir.extract(a,n,facing(),simulate);if(moved>0&&!simulate)changed();return moved;}
 @Override public void tickCore(){super.tickCore();if(level==null||level.isClientSide)return;facingState();if(!portKind.output){int before=reservoir.getStoredAmount();BlockEntityEssentiaReservoir.serverTick(level,worldPosition,getBlockState(),reservoir);if(before!=reservoir.getStoredAmount())changed();}}
 public boolean connectsOn(Direction d){return reservoir.connectsOn(d);}
 public boolean receivesOn(Direction d){return !portKind.output&&reservoir.receivesOn(d);}
 public boolean releasesOn(Direction d){return portKind.output&&reservoir.releasesOn(d);}
 public int roomFor(Holder<IAspect> a,Direction d){return receivesOn(d)?reservoir.roomFor(a,d):0;}
 public EssentiaPull pull(Direction d){return receivesOn(d)?reservoir.pull(d):EssentiaPull.NONE;}
 public int pullThreshold(){return 24;}
 public Holder<IAspect> heldAspect(Direction d){return releasesOn(d)?reservoir.heldAspect(d):null;}
 public int heldAmount(Direction d){return releasesOn(d)?reservoir.heldAmount(d):0;}
 public int insert(Holder<IAspect> a,int n,Direction d,boolean simulate){if(a==null||!receivesOn(d))return 0;var canonical=aspect(level.registryAccess(),id(a));if(canonical==null)return 0;int moved=reservoir.insert(canonical,n,d,simulate);if(moved>0&&!simulate)changed();return moved;}
 public int extract(Holder<IAspect> a,int n,Direction d,boolean simulate){if(a==null||!releasesOn(d))return 0;var canonical=aspect(level.registryAccess(),id(a));if(canonical==null)return 0;int moved=reservoir.extract(canonical,n,d,simulate);if(moved>0&&!simulate)changed();return moved;}
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r){super.saveAdditional(tag,r);tag.put("Reservoir",reservoir.saveWithoutMetadata(r));}
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){super.loadAdditional(tag,r);reservoir.loadWithComponents(tag.getCompound("Reservoir"),r);}
 public static void register(net.neoforged.bus.api.IEventBus bus){bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->dev.mmcrextra.MissionContent.PORT_ENTITIES.forEach((kind,type)->{if(kind.family().equals("essentia"))EssentiaCapabilities.registerConduit(e,type.get(),(be,side)->(IEssentiaConduit)be);}));}
}
