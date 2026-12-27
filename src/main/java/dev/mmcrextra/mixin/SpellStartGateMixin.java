package dev.mmcrextra.mixin;
import dev.mmcrextra.integration.*;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import cn.howxu.mmcr.api.recipe.*;
import cn.howxu.mmcr.api.recipe.requirement.*;
import cn.howxu.mmcr.api.capability.facet.RecipeEnergyPrefetchFacet;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.*;
/** MMCR starts by planning inputs only. Fence the machine before any input payment. */
@Mixin(value=CraftingRuntime.class,remap=false)
public abstract class SpellStartGateMixin {
 @Shadow public abstract MachineControllerBlockEntity controller();
 @Unique private static boolean eotp$busy(cn.howxu.mmcr.api.capability.CapabilitySnapshot snapshot){
  var capabilities=snapshot.capabilities();
  for(int i=0;i<capabilities.size();i++){
   if(capabilities.get(i) instanceof CorePortCapability c
     &&c.port.portKind==CorePortKind.CONTINUOUS_SPELL_OUTPUT&&c.port.casting.remaining()>0)return true;
  }
  return false;
 }
 @Inject(method="prepareStartAttempt(Lcn/howxu/mmcr/api/recipe/MachineRecipe;J)Lcn/howxu/mmcr/internal/runtime/CraftingRuntime$StartPreparation;",at=@At("HEAD"),cancellable=true)
 private void eotp$gatePreparation(MachineRecipe recipe,long parallelism,CallbackInfoReturnable<CraftingRuntime.StartPreparation> cir){if(eotp$busy(controller().componentRuntime().capabilitySnapshot()))cir.setReturnValue(new CraftingRuntime.StartPreparation(CraftingRuntime.PreparationResult.DEFERRED,null));}
 @Inject(method="planStartInputs",at=@At("HEAD"),cancellable=true)
 private static void eotp$gatePayment(CraftingContext context,List<MachineRequirement> requirements,List<RecipeEnergyPrefetchFacet> facets,long parallelism,CallbackInfoReturnable<PlanningResult> cir){
  if(!eotp$busy(context.capabilitySnapshot()))return;
  var req=requirements.stream().filter(CoreRequirement.class::isInstance).findFirst().orElse(requirements.isEmpty()?null:requirements.getFirst());
  if(req!=null)cir.setReturnValue(new PlanningResult(null,RequirementHandlerSupport.blocked(req,new PlanningContext(parallelism,0),BuiltinFailureReasons.MISSING_OUTPUT,Map.of("reason","continuous_spell_active"))));
 }
}
