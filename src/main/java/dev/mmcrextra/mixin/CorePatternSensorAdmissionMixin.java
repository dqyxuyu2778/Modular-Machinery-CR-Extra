package dev.mmcrextra.mixin;
import cn.howxu.mmcr.api.recipe.CraftingContext;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.api.capability.plan.PlanningResult;
import cn.howxu.mmcr.api.capability.facet.RecipeEnergyPrefetchFacet;
import dev.mmcrextra.integration.PatternMaterial;
import dev.mmcrextra.integration.PatternSensorAdmission;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import java.util.List;
/** Reuse native material ownership and per-tick waiting; sensors do not veto pattern delivery. */
@Mixin(targets="cn.howxu.mmcr.internal.runtime.CraftingRuntime",remap=false)
public abstract class CorePatternSensorAdmissionMixin {
 @WrapMethod(method="planStartInputs")
 private static PlanningResult eotp$deferSensors(CraftingContext context,List<MachineRequirement> requirements,
         List<RecipeEnergyPrefetchFacet> facets,long parallelism,Operation<PlanningResult> original){
  boolean pattern=context.capabilitySnapshot().capabilities().stream().anyMatch(PatternMaterial.class::isInstance);
  Boolean previous=PatternSensorAdmission.enter(pattern);
  try{return original.call(context,requirements,facets,parallelism);}finally{PatternSensorAdmission.restore(previous);}
 }
}
