package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.kubejs.MachineRecipeBuilderJS;
import dev.mmcrextra.botania.PortalCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Companion to the existing inputMana and outputMana methods on the 0.2.6 KubeJS builder. */
@Mixin(value=MachineRecipeBuilderJS.class,remap=false)
abstract class RevivedPortalScriptMixin {
    @Unique public MachineRecipeBuilderJS requireAlfheimPortal(int radius, boolean continuous) {
        return ((MachineRecipeBuilderJS)(Object)this).addRequirement(new PortalCondition(radius,continuous));
    }
}

