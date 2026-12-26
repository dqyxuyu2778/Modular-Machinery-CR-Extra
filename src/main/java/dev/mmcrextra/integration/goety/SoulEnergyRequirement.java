package dev.mmcrextra.integration.goety;
import dev.mmcrextra.MMCRExtra;import dev.mmcrextra.integration.*;
import cn.howxu.mmcr.api.capability.*;import cn.howxu.mmcr.api.capability.plan.*;import cn.howxu.mmcr.api.capability.status.*;import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;import cn.howxu.mmcr.api.recipe.requirement.*;
import com.mojang.serialization.*;import com.mojang.serialization.codecs.RecordCodecBuilder;import java.util.*;
public record SoulEnergyRequirement(long amount,List<String> tags) implements MachineRequirement {
 public static final net.minecraft.resources.ResourceLocation ID=MMCRExtra.extraId("soul_energy");
 public static final MapCodec<SoulEnergyRequirement> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.STRING.fieldOf("type").forGetter(r->ID.toString()),Codec.LONG.validate(n->n>0&&n<=Integer.MAX_VALUE?DataResult.success(n):DataResult.error(()->"Soul amount out of range")).fieldOf("amount").forGetter(SoulEnergyRequirement::amount),Codec.STRING.listOf().optionalFieldOf("tags",List.of()).forGetter(SoulEnergyRequirement::tags)).apply(i,(t,n,tags)->new SoulEnergyRequirement(n,tags)));
 public static final RequirementType<SoulEnergyRequirement> TYPE=new RequirementType.Definition<>(ID,CODEC,new Handler());
 public SoulEnergyRequirement{if(amount<1||amount>Integer.MAX_VALUE)throw new IllegalArgumentException("Invalid soul energy amount");tags=List.copyOf(tags);}
 public RequirementType<SoulEnergyRequirement> type(){return TYPE;}public RecipeModifier.IOType io(){return RecipeModifier.IOType.INPUT;}
 public static void register(){RequirementHandlerRegistry.register(TYPE);}
 static ExecutionStatus blocked(SoulEnergyRequirement r,PlanningContext c){return RequirementHandlerSupport.blocked(r,c,BuiltinFailureReasons.MISSING_INPUT,Map.of("soul_energy",Long.toString(r.amount)));}
 public static final class Handler implements RequirementHandler<SoulEnergyRequirement>{
  public RequirementPlan plan(SoulEnergyRequirement r,List<MachineCapability> caps,PlanningContext c){
   var seen=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());
   var ports=caps.stream().filter(CorePortCapability.class::isInstance).map(CorePortCapability.class::cast).map(p->p.port).filter(SoulEnergyPort.class::isInstance).map(SoulEnergyPort.class::cast).filter(p->seen.add(p.supplyIdentity())).toList();
   long available=0;for(var p:ports)available=RequirementHandlerSupport.saturatingAdd(available,c.reservations().nativeAmount(p.supplyIdentity(),0,p.storedAmount()));
   long parallel=Math.min(c.requestedParallelism(),available/r.amount);if(parallel<1)return new RequirementPlan(c.requirementIndex(),0,List.of(),blocked(r,c));
   return RequirementHandlerSupport.deferredPlan(c,parallel,(n,res)->allocate(r,ports,c,n,res,true),RequirementHandlerSupport.reservationFactory((n,res)->allocate(r,ports,c,n,res,false)));
  }
  static RequirementPlan.OperationPlan allocate(SoulEnergyRequirement r,List<SoulEnergyPort> ports,PlanningContext c,long parallel,PlanningReservations res,boolean operations){long remaining=Math.multiplyExact(r.amount,parallel);var allocated=new LinkedHashMap<SoulEnergyPort,Long>();
   for(var p:ports){Object identity=p.supplyIdentity();long actual=p.storedAmount(),n=Math.min(remaining,res.nativeAmount(identity,0,actual));if(n<=0)continue;if(!res.reserveNativeExtract(identity,0,ID,actual>0?ID:null,actual,n))return new RequirementPlan.OperationPlan(List.of(),blocked(r,c));allocated.put(p,n);remaining-=n;if(remaining==0)break;}
   if(remaining>0)return new RequirementPlan.OperationPlan(List.of(),blocked(r,c));if(!operations)return new RequirementPlan.OperationPlan(List.of(),null);
   return new RequirementPlan.OperationPlan(List.of(new NativeCapabilityOperation(){boolean done;public CapabilityResult commit(){if(done)return CapabilityResult.successful();for(var e:allocated.entrySet())if(e.getKey().storedAmount()<e.getValue())return CapabilityResult.failure(blocked(r,c));for(var e:allocated.entrySet())if(!e.getKey().consume(e.getValue()))return CapabilityResult.failure(blocked(r,c));done=true;return CapabilityResult.successful();}}),null);
  }
 }

    @Override public cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy execution() {
        return cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy.START_MATERIAL;
    }
    @Override public float consumptionProbability() { return 1F; }

    @Override public long batchAmount(int duration) { return amount; }
}
