package dev.mmcrextra.mixin;
import cn.howxu.mmcr.api.recipe.requirement.*;
import dev.mmcrextra.integration.CoreRequirement;
import dev.mmcrextra.MMCRExtra;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(targets="cn.howxu.mmcr.internal.runtime.CraftingRuntime",remap=false)
public abstract class CoreOneShotMixin {
 @WrapOperation(method={"restore(Lcn/howxu/mmcr/api/recipe/ActiveMachineRecipe;Lcn/howxu/mmcr/internal/multiblock/StructureClaimRegistry$ResourceDomain;JJJJLcn/howxu/mmcr/internal/runtime/RecipeCommitLedger;)V","commitPreparedStart","savePaidStart","captureInputState(Ljava/util/List;Lcn/howxu/mmcr/api/capability/plan/CraftingPlan;Ljava/util/Set;)V"},at=@At(value="INVOKE",target="Lcn/howxu/mmcr/api/recipe/requirement/RequirementType;equals(Ljava/lang/Object;)Z"),require=4)
 private boolean eotpOnce(RequirementType<?> receiver,Object other,Operation<Boolean> original){return receiver==ItemRequirement.TYPE&&(other==CoreRequirement.TYPES.get(MMCRExtra.id("essentia"))||other==CoreRequirement.TYPES.get(MMCRExtra.id("lumen"))||other instanceof RequirementType<?> type&&(type.id().equals(MMCRExtra.id("spiritus"))||CoreRequirement.nativeInput(type.id())))||original.call(receiver,other);}
}
