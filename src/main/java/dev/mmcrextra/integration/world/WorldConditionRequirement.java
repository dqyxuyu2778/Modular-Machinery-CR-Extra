package dev.mmcrextra.integration.world;
import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import cn.howxu.mmcr.internal.recipe.InputValidationOperation;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.*;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
/** Native non-consumed MMCR condition. Sampling belongs to the port, not the planner. */
public record WorldConditionRequirement(WorldSensorKind kind,List<String> values,int minimum,int maximum,List<String> tags) implements MachineRequirement {
 private static final Map<WorldSensorKind,RequirementType<WorldConditionRequirement>> TYPES=new EnumMap<>(WorldSensorKind.class);
 private static final Codec<WorldSensorKind> KIND=ResourceLocation.CODEC.comapFlatMap(id->{
  if(!id.getNamespace().equals(MMCRExtra.MOD_ID))return DataResult.error(()->"World conditions must use mmcr_extra namespace");
  try{return DataResult.success(WorldSensorKind.fromKey(id.getPath()));}catch(IllegalArgumentException e){return DataResult.error(e::getMessage);}
 },k->MMCRExtra.extraId(k.key()));
 public static final MapCodec<WorldConditionRequirement> CODEC=RecordCodecBuilder.<WorldConditionRequirement>mapCodec(i->i.group(
  KIND.fieldOf("type").forGetter(WorldConditionRequirement::kind),
  Codec.STRING.listOf().optionalFieldOf("values",List.of()).forGetter(WorldConditionRequirement::values),
  Codec.intRange(0,23999).optionalFieldOf("min",0).forGetter(WorldConditionRequirement::minimum),
  Codec.intRange(0,23999).optionalFieldOf("max",23999).forGetter(WorldConditionRequirement::maximum),
  Codec.STRING.listOf().optionalFieldOf("tags",List.of()).forGetter(WorldConditionRequirement::tags)
 ).apply(i,WorldConditionRequirement::new));
 public WorldConditionRequirement {
  Objects.requireNonNull(kind);values=List.copyOf(values);tags=List.copyOf(tags);
  if(minimum<0||minimum>23999||maximum<0||maximum>23999)throw new IllegalArgumentException("Time bounds must be 0..23999");
  if(kind==WorldSensorKind.TIME){if(!values.isEmpty())throw new IllegalArgumentException("Time uses min/max, not values");}
  else {
   if(values.isEmpty())throw new IllegalArgumentException("Sensor values cannot be empty");
   if(minimum!=0||maximum!=23999)throw new IllegalArgumentException("Only time supports min/max");
   for(String value:values)switch(kind){
    case WEATHER->{if(!Set.of("clear","rain","thunder").contains(value))throw new IllegalArgumentException("Weather must be clear, rain or thunder");}
    case MOON_PHASE->{if(!Set.of("0","1","2","3","4","5","6","7").contains(value))throw new IllegalArgumentException("Moon phase must be 0..7");}
    case DIMENSION->{if(ResourceLocation.tryParse(value)==null||!value.contains(":"))throw new IllegalArgumentException("Dimension must be a namespaced ID");}
    default->throw new IllegalStateException();
   }
  }
 }
 public static void register(){for(var kind:WorldSensorKind.values()){var type=new RequirementType.Definition<WorldConditionRequirement>(MMCRExtra.extraId(kind.key()),CODEC,new Handler());TYPES.put(kind,type);RequirementHandlerRegistry.register(type);}}
 @Override public RequirementType<WorldConditionRequirement> type(){return TYPES.get(kind);}
 @Override public RecipeModifier.IOType io(){return RecipeModifier.IOType.INPUT;}
 public boolean matches(WorldSensorPort port){var r=port.reading();return port.portKind.family().equals(kind.key())&&r!=null&&r.matches(kind,values,minimum,maximum);}
 public static final class Handler implements RequirementHandler<WorldConditionRequirement> {
  @Override public RequirementPlan plan(WorldConditionRequirement r,List<MachineCapability> caps,PlanningContext context){
   // Use the same validation in native start planning and running recipe checks.
   var ports=caps.stream().filter(CorePortCapability.class::isInstance).map(CorePortCapability.class::cast).map(c->c.port).filter(WorldSensorPort.class::isInstance).map(WorldSensorPort.class::cast).distinct().toList();
   var failure=RequirementHandlerSupport.blocked(r,context,BuiltinFailureReasons.MISSING_INPUT,Map.of("condition",r.kind.key()));
   if(ports.stream().noneMatch(r::matches))return new RequirementPlan(context.requirementIndex(),0,List.of(),failure);
   var check=new InputValidationOperation(()->ports.stream().anyMatch(r::matches)?CapabilityResult.successful():CapabilityResult.failure(failure));
   return new RequirementPlan(context.requirementIndex(),context.requestedParallelism(),List.of(check),null);
  }
 }
}
