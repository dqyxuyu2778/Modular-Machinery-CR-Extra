package dev.mmcrextra.mixin;
import cn.howxu.mmcr.internal.recipe.RequirementPlanner;
import cn.howxu.mmcr.util.IOType;
import dev.mmcrextra.MMCRExtra;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=RequirementPlanner.class,remap=false)
public abstract class CoreMaterialScopeMixin {
 @Inject(method="isMaterialInput",at=@At("HEAD"),cancellable=true)
 private static void eotpMaterial(IOType io,ResourceLocation id,CallbackInfoReturnable<Boolean> ci){if(io==IOType.INPUT&&(id.equals(MMCRExtra.id("essentia"))||id.equals(MMCRExtra.id("lumen"))))ci.setReturnValue(true);}
}
