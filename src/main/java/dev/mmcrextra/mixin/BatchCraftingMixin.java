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
 @Inject(method="resolve",at=@At("RETURN"),cancellable=true)
 private void batchLimits(MachineRecipe recipe,ControllerRuntimeSnapshot snapshot,CallbackInfoReturnable<EffectiveRecipe> ci){var base=ci.getReturnValue();var adjusted=BatchSupport.limits(controller,base);if(adjusted!=base)ci.setReturnValue(adjusted);}
 @WrapOperation(method={"preparePatternStart(Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLjava/util/List;Lnet/minecraft/core/BlockPos;Ljava/util/function/LongFunction;)Lcn/howxu/mmcr/internal/runtime/CraftingRuntime$PreparedStart;"},at=@At(value="INVOKE",target="Lcn/howxu/mmcr/internal/runtime/CraftingRuntime;planPrefetches(Ljava/util/List;IJLjava/util/List;)Ljava/util/List;"))
 private List<?> batchDuration(CraftingRuntime self,List<MachineRequirement> requirements,int duration,long parallelism,List<RecipeEnergyPrefetchFacet> facets,Operation<List<?>> original,
  @Local(argsOnly=true) MachineRecipe recipe,@Local(name="effective") LocalRef<RecipeStartContext.ExecutionSnapshot> effective){
  int updated=BatchSupport.duration(controller,recipe,duration,parallelism);
  if(updated!=duration){var old=effective.get();effective.set(new RecipeStartContext.ExecutionSnapshot(updated,old.requirements(),old.outputs()));}
  return original.call(self,requirements,updated,parallelism,facets);
 }

 // Ordinary work is now priced and then submitted. Update the snapshot once before it is captured
 // by the debit callback. Pattern starts retain their own planPrefetches hook above.
 @Inject(method="submitCandidate(Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLcn/howxu/mmcr/api/recipe/InputScope;Ljava/util/function/BooleanSupplier;Ljava/util/function/Consumer;Ljava/util/function/DoubleSupplier;)V",
         at=@At(value="NEW",target="cn/howxu/mmcr/internal/runtime/CraftingRuntime$PreparedStart"), require=1)
 private void extra$batchPriced(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci,
        @Local(argsOnly=true) MachineRecipe recipe, @Local(name="batches") long batches,
        @Local(name="execution") LocalRef<RecipeStartContext.ExecutionSnapshot> execution) {
  var prior=execution.get();
  int updated=BatchSupport.duration(controller,recipe,prior.duration(),batches);
  if (updated!=prior.duration()) execution.set(new RecipeStartContext.ExecutionSnapshot(
       updated,prior.requirements(),prior.outputs()));
 }
}
