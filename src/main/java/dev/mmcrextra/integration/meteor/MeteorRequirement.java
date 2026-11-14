package dev.mmcrextra.integration.meteor;
import dev.mmcrextra.MMCRExtra;import dev.mmcrextra.integration.*;import cn.howxu.mmcr.api.capability.*;import cn.howxu.mmcr.api.capability.plan.*;import cn.howxu.mmcr.api.capability.status.*;import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;import cn.howxu.mmcr.api.recipe.requirement.*;import com.mojang.serialization.*;import com.mojang.serialization.codecs.RecordCodecBuilder;import net.minecraft.resources.ResourceLocation;import java.util.*;
public record MeteorRequirement(ResourceLocation catalyst,List<String> tags) implements MachineRequirement {
 public static final ResourceLocation ID=MMCRExtra.extraId("meteor");
 public static final MapCodec<MeteorRequirement> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.STRING.fieldOf("type").forGetter(r->ID.toString()),ResourceLocation.CODEC.fieldOf("catalyst").forGetter(MeteorRequirement::catalyst),Codec.STRING.listOf().optionalFieldOf("tags",List.of()).forGetter(MeteorRequirement::tags)).apply(i,(t,c,tags)->new MeteorRequirement(c,tags)));
 public static final RequirementType<MeteorRequirement> TYPE=new RequirementType.Definition<>(ID,CODEC,new Handler());
 public MeteorRequirement{Objects.requireNonNull(catalyst);tags=List.copyOf(tags);}public RequirementType<MeteorRequirement> type(){return TYPE;}public RecipeModifier.IOType io(){return RecipeModifier.IOType.OUTPUT;}
 public static void register(){RequirementHandlerRegistry.register(TYPE);cn.howxu.mmcr.api.recipe.OutputRegistry.register(MeteorOutput.TYPE);}
 public static final class Handler implements RequirementHandler<MeteorRequirement>{
  public RequirementPlan plan(MeteorRequirement r,List<MachineCapability> caps,PlanningContext c){var port=caps.stream().filter(CorePortCapability.class::isInstance).map(CorePortCapability.class::cast).map(p->p.port).filter(MeteorPort.class::isInstance).map(MeteorPort.class::cast).filter(p->p.canAccept(r.catalyst)&&c.reservations().nativeAmount(p,0,0)==0).findFirst().orElse(null);
   var failure=RequirementHandlerSupport.blocked(r,c,BuiltinFailureReasons.MISSING_OUTPUT,Map.of("meteor",r.catalyst.toString()));if(port==null)return new RequirementPlan(c.requirementIndex(),0,List.of(),failure);
   return RequirementHandlerSupport.deferredPlan(c,1,(n,res)->allocate(r,port,res,true,failure),RequirementHandlerSupport.reservationFactory((n,res)->allocate(r,port,res,false,failure)));
  }
  static RequirementPlan.OperationPlan allocate(MeteorRequirement r,MeteorPort p,PlanningReservations res,boolean operations,ExecutionStatus failure){if(!p.canAccept(r.catalyst)||!res.reserveNativeInsert(p,0,ID,null,0,1,1))return new RequirementPlan.OperationPlan(List.of(),failure);if(!operations)return new RequirementPlan.OperationPlan(List.of(),null);return new RequirementPlan.OperationPlan(List.of(new NativeCapabilityOperation(){boolean done;public CapabilityResult commit(){if(done)return CapabilityResult.successful();if(!p.enqueue(r.catalyst))return CapabilityResult.failure(failure);done=true;return CapabilityResult.successful();}}),null);}
 }
}
