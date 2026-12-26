package dev.mmcrextra.integration.lumen;
import dev.mmcrextra.integration.*;
import dev.mmcrextra.MissionContent;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import hellfirepvp.astralsorcery.common.lumen.*;
import hellfirepvp.astralsorcery.common.lumen.capability.*;
import hellfirepvp.astralsorcery.common.lumen.transfer.LumenRequestHelper;
import hellfirepvp.astralsorcery.common.lib.*;
import hellfirepvp.astralsorcery.common.util.LumenUtil;
import java.util.*;
/** Recipe-driven native relayed requests, using the crystallizer's 80 tick / 200 L cadence. */
public final class LumenPort extends NativeStoragePort implements ResourceDemand {
 public static final int CAPACITY_PER_TYPE=10000;
 private final LumenStackList contents=LumenStackList.create();
 private final Map<ResourceLocation,Long> requested=new LinkedHashMap<>();
 private final LumenHandlerView storage=new LumenHandlerView(contents,EnumSet.allOf(Direction.class),l->changed(),l->CAPACITY_PER_TYPE,LumenHandlerView.InputFilter.NO_FILTER,LumenHandlerView.ExtractFilter.NO_FILTER);
 private final LumenHandlerView external=new LumenHandlerView(contents,EnumSet.allOf(Direction.class),l->changed(),l->CAPACITY_PER_TYPE,LumenHandlerView.InputFilter.NO_FILTER,LumenHandlerView.ExtractFilter.NO_EXTRACT);
 public LumenPort(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);}
 private static Lumen lumen(ResourceLocation id){return RegistriesAS.REGISTRY_LUMEN.get(id);}
 @Override public boolean acceptsResource(ResourceLocation id){var l=lumen(id);return l!=null&&l!=LumenAS.NONE.get();}
 @Override public java.util.Map<ResourceLocation,cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact> availability(ResourceLocation family) {
  var facts = new java.util.HashMap<ResourceLocation,cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact>();
  for (var stack : contents.getLumenStacks()) {
   if (!stack.isEmpty()) facts.put(RegistriesAS.REGISTRY_LUMEN.getKey(stack.getLumen()),
      new cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact(stack.getAmount(),0,-stack.getAmount()));
  }
  facts.put(family,signalFact());
  return facts;
 }
 @Override public long capacity(){return CAPACITY_PER_TYPE*Math.max(1,RegistriesAS.REGISTRY_LUMEN.size()-1);}
 @Override public long storedAmount(){return contents.getLumenStacks().stream().mapToLong(LumenStack::getAmount).sum();}
 @Override public long amount(ResourceLocation id){return acceptsResource(id)?contents.getLumenStack(lumen(id)).map(LumenStack::getAmount).orElse(0):0;}
 @Override public String details(){return contents.getLumenStacks().stream().filter(s->!s.isEmpty()).map(s->s.getLumen().getName().getString()+": "+s.getAmount()).collect(java.util.stream.Collectors.joining(";"));}
 @Override public long move(ResourceLocation id,long amount,boolean insert,boolean simulate){if(amount<=0||!acceptsResource(id))return 0;int n=(int)Math.min(Integer.MAX_VALUE,amount);var action=simulate?ILumenHandler.Action.SIMULATE:ILumenHandler.Action.EXECUTE;return insert?storage.fill(lumen(id).stack(n),action):storage.drain(lumen(id),n,action).getAmount();}
 @Override public void request(ResourceLocation id,long amount){if(acceptsResource(id)&&amount>0)requested.merge(id,Math.min(CAPACITY_PER_TYPE,amount),Math::max);}
 @Override public void tickCore(){super.tickCore();if(!(level instanceof ServerLevel server)||level.getGameTime()%80!=0)return;
  var iterator=requested.entrySet().iterator();while(iterator.hasNext()){var e=iterator.next();int n=(int)Math.min(200,e.getValue()-amount(e.getKey()));if(n<=0){iterator.remove();continue;}var draw=lumen(e.getKey()).stack(n);
   LumenRequestHelper.requestRelayed(level,worldPosition,draw).ifPresent(chain->{var moved=LumenUtil.tryChainTransfer(storage,level,chain,draw,ILumenHandler.Action.EXECUTE);if(!moved.isEmpty())chain.playTransferEffect(server,moved.getLumen());});
  }
 }
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r){super.saveAdditional(tag,r);LumenStackList.CODEC.encodeStart(r.createSerializationContext(NbtOps.INSTANCE),contents).result().ifPresent(t->tag.put("Lumen",t));}
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){super.loadAdditional(tag,r);contents.clear();requested.clear();if(tag.contains("Lumen"))LumenStackList.CODEC.parse(r.createSerializationContext(NbtOps.INSTANCE),tag.get("Lumen")).result().ifPresent(list->list.getLumenStacks().forEach(contents::setLumenStack));}
 public static void register(net.neoforged.bus.api.IEventBus bus){bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(ILumenHandler.BLOCK,MissionContent.PORT_ENTITIES.get(CorePortKind.LUMEN_INPUT).get(),(be,side)->((LumenPort)be).external));}
}
