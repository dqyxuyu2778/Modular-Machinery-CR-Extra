package dev.mmcrextra.integration;
import dev.mmcrextra.MMCRExtra;
import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import cn.howxu.mmcr.internal.recipe.InputValidationOperation;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
public record CoreRequirement(ResourceLocation kind,RecipeModifier.IOType io,ResourceLocation key,long amount,double minimum,double maximum,int spellLevel,boolean continuous,List<String> tags) implements MachineRequirement {
 public static final Map<ResourceLocation,RequirementType<CoreRequirement>> TYPES=new LinkedHashMap<>();
 public static final MapCodec<CoreRequirement> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
  ResourceLocation.CODEC.fieldOf("type").forGetter(CoreRequirement::kind),
  RecipeModifier.IO_TYPE_CODEC.optionalFieldOf("io",RecipeModifier.IOType.INPUT).forGetter(CoreRequirement::io),
  ResourceLocation.CODEC.optionalFieldOf("key",ResourceLocation.withDefaultNamespace("empty")).forGetter(CoreRequirement::key),
  Codec.LONG.validate(n->n>0&&n<=Integer.MAX_VALUE?DataResult.success(n):DataResult.error(()->"amount out of range")).optionalFieldOf("amount",1L).forGetter(CoreRequirement::amount),
  Codec.DOUBLE.optionalFieldOf("min",0D).forGetter(CoreRequirement::minimum),Codec.DOUBLE.optionalFieldOf("max",Double.MAX_VALUE).forGetter(CoreRequirement::maximum),
  Codec.intRange(1,100).optionalFieldOf("spell_level",1).forGetter(CoreRequirement::spellLevel),Codec.BOOL.optionalFieldOf("continuous",false).forGetter(CoreRequirement::continuous),
  Codec.STRING.listOf().optionalFieldOf("tags",List.of()).forGetter(CoreRequirement::tags)).apply(i,CoreRequirement::new));
 public CoreRequirement {
  tags=List.copyOf(tags);if(amount<1||amount>Integer.MAX_VALUE)throw new IllegalArgumentException("Invalid resource amount");String name=kind.getPath();
  if(!(kind.getNamespace().equals(MMCRExtra.CONTENT_NAMESPACE)&&List.of("biome","essentia","lumen","radiation","spell").contains(name))&&!nativeInput(kind))throw new IllegalArgumentException("Unknown EOTP requirement");
  if(!Double.isFinite(minimum)||!Double.isFinite(maximum)||minimum<0||maximum<minimum)throw new IllegalArgumentException("Invalid radiation interval");
  if((name.equals("biome")||name.equals("radiation")||name.equals("lumen")||nativeInput(kind))&&io!=RecipeModifier.IOType.INPUT)throw new IllegalArgumentException("Condition/lumen interfaces are inputs");
  if(name.equals("spell")&&io!=RecipeModifier.IOType.OUTPUT)throw new IllegalArgumentException("Spells run after recipe completion, as outputs");
 }
 public static boolean nativeInput(ResourceLocation id){return id.getNamespace().equals(MMCRExtra.MOD_ID)&&List.of("element","ember","soul_energy").contains(id.getPath());}
 public static void register(){for(var name:List.of("biome","essentia","lumen","radiation","spell","element","ember")){if(!dev.mmcrextra.Integrations.family(name))continue;var id=List.of("element","ember").contains(name)?MMCRExtra.extraId(name):MMCRExtra.id(name);RequirementType<CoreRequirement> type=name.equals("lumen")?new LumenRequirementType():new RequirementType.Definition<CoreRequirement>(id,CODEC,new Handler());TYPES.put(id,type);RequirementHandlerRegistry.register(type);}}
 @Override public RequirementType<CoreRequirement> type(){return TYPES.get(kind);}
 public ResourceLocation resource(){return key;}
 private static boolean condition(CoreRequirement r,CorePortEntity p){return r.kind.getPath().equals("biome")?p.hasBiome(r.key):p.radiation()>=r.minimum&&p.radiation()<=r.maximum;}
 private static ExecutionStatus blocked(CoreRequirement r,PlanningContext c){return RequirementHandlerSupport.blocked(r,c,r.io==RecipeModifier.IOType.INPUT?BuiltinFailureReasons.MISSING_INPUT:BuiltinFailureReasons.MISSING_OUTPUT,Map.of("key",r.key.toString()));}
 public static final class Handler implements RequirementHandler<CoreRequirement> {
  @Override public RequirementPlan plan(CoreRequirement r,List<MachineCapability> caps,PlanningContext c){
   var ports=caps.stream().filter(CorePortCapability.class::isInstance).map(CorePortCapability.class::cast).map(cap->cap.port).distinct().toList();
   if(r.kind.getPath().equals("biome")||r.kind.getPath().equals("radiation")){
    if(ports.stream().noneMatch(p->condition(r,p)))return new RequirementPlan(c.requirementIndex(),0,List.of(),blocked(r,c));
    var op=new InputValidationOperation(()->{ports.forEach(CorePortEntity::refreshSensors);return ports.stream().anyMatch(p->condition(r,p))?CapabilityResult.successful():CapabilityResult.failure(blocked(r,c));});
    return new RequirementPlan(c.requirementIndex(),c.requestedParallelism(),List.of(op),null);
   }
   if(r.kind.getPath().equals("spell")){
    var port=ports.stream().filter(p->p.casting.canCast(r.key,r.spellLevel,r.continuous)).findFirst().orElse(null);
    if(port==null)return new RequirementPlan(c.requirementIndex(),0,List.of(),blocked(r,c));
    return new RequirementPlan(c.requirementIndex(),1,List.of((NativeCapabilityOperation)()->port.casting.start(r.key,r.spellLevel,r.continuous)?CapabilityResult.successful():CapabilityResult.failure(blocked(r,c))),null).preparedAt(1);
   }
   ResourceLocation key;try{key=r.resource();}catch(Exception e){return new RequirementPlan(c.requirementIndex(),0,List.of(),blocked(r,c));}
   var resources=caps.stream().filter(CoreResourceAccess.class::isInstance).map(CoreResourceAccess.class::cast).toList();
   if(r.kind.getPath().equals("lumen"))for(var port:ports)if(port instanceof ResourceDemand demand)demand.request(key,r.amount);
   boolean insert=r.io==RecipeModifier.IOType.OUTPUT;long available=0;
   for(var p:resources)available=RequirementHandlerSupport.saturatingAdd(available,p.available(key,insert,c.reservations()));
   long parallel=Math.min(c.requestedParallelism(),available/r.amount);if(parallel<=0)return new RequirementPlan(c.requirementIndex(),0,List.of(),blocked(r,c));
   return RequirementHandlerSupport.deferredPlan(c,parallel,(n,res)->allocate(r,resources,c,key,insert,n,res,true),RequirementHandlerSupport.reservationFactory((n,res)->allocate(r,resources,c,key,insert,n,res,false)));
  }
  private static RequirementPlan.OperationPlan allocate(CoreRequirement r,List<CoreResourceAccess> ports,PlanningContext c,ResourceLocation key,boolean insert,long parallel,PlanningReservations res,boolean operations){
   long remaining=Math.multiplyExact(r.amount,parallel);var result=new ArrayList<CapabilityOperation>();
   for(var p:ports){long n=Math.min(remaining,p.available(key,insert,res));if(n<=0)continue;
    if(!p.reserve(key,n,insert,res))return new RequirementPlan.OperationPlan(List.of(),blocked(r,c));
    if(operations)result.add(new NativeCapabilityOperation(){private boolean committed;public CapabilityResult commit(){if(committed)return CapabilityResult.successful();if(!p.transfer(key,n,insert))return CapabilityResult.failure(blocked(r,c));committed=true;return CapabilityResult.successful();}});
    remaining-=n;if(remaining==0)break;
   }
   return new RequirementPlan.OperationPlan(result,remaining==0?null:blocked(r,c));
  }
 }
}
