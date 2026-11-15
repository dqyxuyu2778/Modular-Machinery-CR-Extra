package dev.mmcrextra.mixin;
import cn.howxu.mmcr.internal.runtime.*;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import cn.howxu.mmcr.api.recipe.*;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.api.machine.definition.RecipeStartContext;
import cn.howxu.mmcr.api.capability.facet.RecipeEnergyPrefetchFacet;
import dev.mmcrextra.batch.BatchSupport;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.List;
@Mixin(value=CraftingRuntime.class,remap=false)
public abstract class BatchCraftingMixin {
 @Shadow @Final private MachineControllerBlockEntity controller;
 @Shadow private EffectiveRecipe cachedEffectiveRecipe;
 @Inject(method="resolve",at=@At("RETURN"),cancellable=true)
 private void batchLimits(MachineRecipe recipe,ControllerRuntimeSnapshot snapshot,CallbackInfoReturnable<EffectiveRecipe> ci){var adjusted=BatchSupport.limits(controller,ci.getReturnValue());cachedEffectiveRecipe=adjusted;ci.setReturnValue(adjusted);}
 @WrapOperation(method={"preparePatternStart(Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLjava/util/List;Lnet/minecraft/core/BlockPos;Ljava/util/function/LongFunction;)Lcn/howxu/mmcr/internal/runtime/CraftingRuntime$PreparedStart;","start(Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLcn/howxu/mmcr/api/machine/definition/RecipeStartContext$ExecutionSnapshot;)Lcn/howxu/mmcr/api/recipe/helper/CraftingStatus;"},at=@At(value="INVOKE",target="Lcn/howxu/mmcr/internal/runtime/CraftingRuntime;planPrefetches(Ljava/util/List;IJLjava/util/List;)Ljava/util/List;"))
 private List<?> batchDuration(CraftingRuntime self,List<MachineRequirement> requirements,int duration,long parallelism,List<RecipeEnergyPrefetchFacet> facets,Operation<List<?>> original,
  @Local(argsOnly=true) MachineRecipe recipe,@Local(name="effective") LocalRef<RecipeStartContext.ExecutionSnapshot> effective){
  int updated=BatchSupport.duration(controller,recipe,duration,parallelism);
  if(updated!=duration){var old=effective.get();effective.set(new RecipeStartContext.ExecutionSnapshot(updated,old.requirements(),old.outputs()));}
  return original.call(self,requirements,updated,parallelism,facets);
 }
}
