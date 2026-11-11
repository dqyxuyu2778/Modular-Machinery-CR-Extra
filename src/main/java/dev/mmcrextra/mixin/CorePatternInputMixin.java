package dev.mmcrextra.mixin;
import appeng.api.stacks.*;
import appeng.helpers.externalstorage.GenericStackInv;
import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.PatternInterfaceCraftingMachine;
import dev.mmcrextra.integration.PatternResourceCapability;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.*;
@Mixin(value=PatternInterfaceCraftingMachine.class,remap=false)
public abstract class CorePatternInputMixin {
 @WrapMethod(method="hasSupportedKey")
 private static boolean eotpSupported(AEKey key,Operation<Boolean> original){return dev.mmcrextra.integration.me.ResourceKeys.supported(key)||original.call(key);}
 @WrapMethod(method="requestCapabilities")
 private static List<MachineCapability> eotpInputs(GenericStackInv inv,KeyCounter[] inputs,Operation<List<MachineCapability>> original){var list=new ArrayList<>(original.call(inv,inputs));if(dev.mmcrextra.Integrations.family("essentia"))list.add(new PatternResourceCapability(inv,"essentia"));if(dev.mmcrextra.Integrations.family("lumen"))list.add(new PatternResourceCapability(inv,"lumen"));return List.copyOf(list);}
}
