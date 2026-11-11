package dev.mmcrextra.integration.apotheosis;
import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import cn.howxu.mmcr.internal.recipe.InputValidationOperation;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.*;
import java.util.*;
/** Unconsumed per-tick condition, using the same native MMCR validation stage as the other sensors. */
public record ApotheosisRequirement(ApotheosisStat stat,double minimum,double maximum,List<String> tags) implements MachineRequirement {
 private static final Codec<Double> BOUND=Codec.DOUBLE.validate(n->Double.isFinite(n)&&n>=0&&n<=100&&java.math.BigDecimal.valueOf(n).stripTrailingZeros().scale()<=1?DataResult.success(n):DataResult.error(()->"Apotheosis bounds must be 0..100 with at most one decimal place"));
 public static final MapCodec<ApotheosisRequirement> CODEC=RecordCodecBuilder.<ApotheosisRequirement>mapCodec(i->i.group(
  Codec.STRING.fieldOf("type").forGetter(r->"eotp_core:apotheosis"),ApotheosisStat.CODEC.fieldOf("stat").forGetter(ApotheosisRequirement::stat),
  BOUND.optionalFieldOf("min",0D).forGetter(ApotheosisRequirement::minimum),BOUND.optionalFieldOf("max",100D).forGetter(ApotheosisRequirement::maximum),
  Codec.STRING.listOf().optionalFieldOf("tags",List.of()).forGetter(ApotheosisRequirement::tags)
 ).apply(i,(ignored,s,min,max,tags)->new ApotheosisRequirement(s,min,max,tags))).validate(r->r.minimum<=r.maximum?DataResult.success(r):DataResult.error(()->"Minimum exceeds maximum"));
 public static final RequirementType<ApotheosisRequirement> TYPE=new RequirementType.Definition<>(MMCRExtra.id("apotheosis"),CODEC,new Handler());
 public ApotheosisRequirement{Objects.requireNonNull(stat);if(!Double.isFinite(minimum)||!Double.isFinite(maximum)||minimum<0||maximum>100||minimum>maximum)throw new IllegalArgumentException("Invalid Apotheosis range");tags=List.copyOf(tags);}
 public RequirementType<ApotheosisRequirement> type(){return TYPE;}
 public RecipeModifier.IOType io(){return RecipeModifier.IOType.INPUT;}
 public static void register(){RequirementHandlerRegistry.register(TYPE);}
 public boolean matches(ApotheosisStats.Reading r){return r.valid()&&r.value(stat)>=minimum&&r.value(stat)<=maximum;}
 public static final class Handler implements RequirementHandler<ApotheosisRequirement>{
  public RequirementPlan plan(ApotheosisRequirement r,List<MachineCapability> caps,PlanningContext c){
   if(PatternSensorAdmission.active())return new RequirementPlan(c.requirementIndex(),c.requestedParallelism(),List.of(),null);
   var ports=caps.stream().filter(CorePortCapability.class::isInstance).map(CorePortCapability.class::cast).map(cap->cap.port).filter(p->p.portKind==CorePortKind.APOTHEOSIS_SENSOR).distinct().toList();
   var failure=RequirementHandlerSupport.blocked(r,c,BuiltinFailureReasons.MISSING_INPUT,Map.of("stat",r.stat.getSerializedName(),"min",ApotheosisStat.format(r.minimum),"max",ApotheosisStat.format(r.maximum)));
   if(ports.stream().noneMatch(p->r.matches(ApotheosisStats.read(p))))return new RequirementPlan(c.requirementIndex(),0,List.of(),failure);
   var check=new InputValidationOperation(()->ports.stream().anyMatch(p->r.matches(ApotheosisStats.read(p)))?CapabilityResult.successful():CapabilityResult.failure(failure));
   return new RequirementPlan(c.requirementIndex(),c.requestedParallelism(),List.of(check),null);
  }
 }
}
