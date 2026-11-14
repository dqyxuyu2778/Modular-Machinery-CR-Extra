package dev.mmcrextra.mixin;
import cn.howxu.mmcr.api.recipe.requirement.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import dev.mmcrextra.integration.CoreRequirement;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.*;
@Mixin(targets="cn.howxu.mmcr.api.recipe.ActiveMachineRecipe$InputConsumptionPlan",remap=false,priority=2000)
public abstract class CoreConsumptionPlanMixin {
 @Shadow public abstract boolean isValidFor(List<MachineRequirement> requirements);
 @Inject(method="isValidFor(Ljava/util/List;)Z",at=@At("HEAD"),cancellable=true)
 private void eotpValidate(List<MachineRequirement> requirements,CallbackInfoReturnable<Boolean> ci){if(requirements==null)return;var copy=new ArrayList<>(requirements);boolean changed=false;
  for(int i=0;i<copy.size();i++)if(CoreRequirement.nativeInput(copy.get(i).type().id()) || copy.get(i).type().id().equals(dev.mmcrextra.MMCRExtra.id("spiritus")) || copy.get(i) instanceof CoreRequirement r&&r.io()==RecipeModifier.IOType.INPUT&&(r.kind().getPath().equals("essentia")||r.kind().getPath().equals("lumen"))){copy.set(i,ItemRequirement.input(new cn.howxu.mmcr.api.recipe.ItemInput(net.minecraft.world.item.Items.PAPER,1)));changed=true;}
  // Re-enter the native validator with equivalent material classifications; preserve other integrations' validation.
  if(changed)ci.setReturnValue(isValidFor(copy));
 }
}
