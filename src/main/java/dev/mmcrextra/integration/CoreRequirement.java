package dev.mmcrextra.integration;
import dev.mmcrextra.MMCRExtra;
import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
public record CoreRequirement(ResourceLocation kind,RecipeModifier.IOType io,ResourceLocation key,long amount,double minimum,double maximum,int spellLevel,boolean continuous,List<String> tags) implements MachineRequirement, SensorPlan.Admission {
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
 public static void register(){for(var name:List.of("biome","essentia","lumen","radiation","spell","element","ember")){if(!dev.mmcrextra.Integrations.family(name))continue;var id=List.of("element","ember").contains(name)?MMCRExtra.extraId(name):MMCRExtra.id(name);RequirementType<CoreRequirement> type=name.equals("lumen")?new LumenRequirementType():new RequirementType.Definition<CoreRequirement>(id,CODEC,new Handler());if(name.equals("essentia") || name.equals("lumen")) cn.howxu.mmcr.api.recipe.InputScopeFamilies.isolated(id);
  TYPES.put(id,type);RequirementHandlerRegistry.register(type);}}
 @Override public RequirementType<CoreRequirement> type(){return TYPES.get(kind);}
 public ResourceLocation resource(){return key;}
 static ExecutionStatus blocked(CoreRequirement r,PlanningContext c){return RequirementHandlerSupport.blocked(r,c,r.io==RecipeModifier.IOType.INPUT?BuiltinFailureReasons.MISSING_INPUT:BuiltinFailureReasons.MISSING_OUTPUT,Map.of("key",r.key.toString()));}
 private boolean sensor() {
  return kind.getPath().equals("biome") || kind.getPath().equals("radiation");
 }
 @Override public boolean checksPatternAdmission() { return sensor(); }

 private static final SensorPlan.Observation<CoreRequirement, CorePortEntity> CONDITIONS = new SensorPlan.Observation<>() {
  @Override protected CorePortEntity sensor(MachineCapability capability) {
   return SensorPlan.port(capability, CorePortEntity.class);
  }

  @Override protected boolean matches(CoreRequirement condition, CorePortEntity port) {
   port.refreshSensors();
   if (condition.kind.getPath().equals("biome")) return port.hasBiome(condition.key);
   double radiation = port.radiation();
   return radiation >= condition.minimum && radiation <= condition.maximum;
  }

  @Override protected Map<String, String> failureDetails(CoreRequirement condition) {
   return Map.of("key", condition.key.toString());
  }
 };

 public static final class Handler implements RequirementHandler<CoreRequirement> {
  @Override public CapabilityResult checkStart(CoreRequirement r, List<MachineCapability> ports, PlanningContext c) {
   return r.sensor() ? CONDITIONS.checkStart(r, ports, c) : CapabilityResult.successful();
  }
  @Override public RequirementPlan plan(CoreRequirement r,List<MachineCapability> caps,PlanningContext c){
   String kind = r.kind.getPath();
   if (r.sensor()) return CONDITIONS.plan(r, caps, c);
   if (kind.equals("spell")) {
    if (r.continuous) return ContinuousSpellPlan.plan(r, caps, c,
            cap -> cap instanceof CorePortCapability source && !source.port.isRemoved()
                    ? source.port.casting : SpellControl.NONE);
    for (var capability : caps) {
     if (!(capability instanceof CorePortCapability cap)) continue;
     var cast = cap.port.casting;
     if (cast.canCast(r.key, r.spellLevel, r.continuous))
      return RequirementHandlerSupport.deferredPlan(c, 1, (count, reservations) ->
              new RequirementPlan.OperationPlan(List.of((NativeCapabilityOperation)() ->
          cast.start(r.key,r.spellLevel,r.continuous) ? CapabilityResult.successful() : CapabilityResult.failure(blocked(r,c))),null));
    }
    return new RequirementPlan(c.requirementIndex(),0,List.of(),blocked(r,c));
   }
   ResourceLocation key;try{key=r.resource();}catch(Exception e){return new RequirementPlan(c.requirementIndex(),0,List.of(),blocked(r,c));}
   boolean insert=r.io==RecipeModifier.IOType.OUTPUT;
   long available=0;
   var resources = new ArrayList<CoreResourceAccess>(caps.size());
   for (var cap : caps) {
    if (!(cap instanceof CoreResourceAccess resource)) continue;
    if (kind.equals("lumen") && cap instanceof CorePortCapability core && core.port instanceof ResourceDemand demand)
     demand.request(key,r.amount);
    resources.add(resource);
    available=RequirementHandlerSupport.saturatingAdd(available, resource.available(key,insert,c.reservations()));
   }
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

    public boolean isPatternMaterial() {
        return kind.equals(dev.mmcrextra.MMCRExtra.id("essentia"))
            || kind.equals(dev.mmcrextra.MMCRExtra.id("lumen"));
    }
    @Override public cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy execution() {
        // Sensors still validate during work. Neither conditions nor casts are input payments.
        if (sensor()) return RequirementExecutionPolicy.PREFLIGHT_INPUT;
        return io.isInput() && (isPatternMaterial() || nativeInput(kind))
                ? cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy.START_MATERIAL
                : cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy.LEGACY;
    }
    @Override public long batchAmount(int duration) {
        return isPatternMaterial() || nativeInput(kind) ? amount : io.isInput() ? 0L : -1L;
    }
    @Override public Object batchIdentity(com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops) {
        return key;
    }
    @Override public float consumptionProbability() {
        return execution().recordsStartPayment() ? 1F : Float.NaN;
    }
}
