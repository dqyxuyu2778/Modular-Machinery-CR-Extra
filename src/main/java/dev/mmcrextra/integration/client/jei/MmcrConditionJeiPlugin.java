package dev.mmcrextra.integration.client.jei;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IModIngredientRegistration;
import net.minecraft.resources.ResourceLocation;
/** Integration adapters only; conditions are rendered directly in native recipe metadata. */
@JeiPlugin
public final class MmcrConditionJeiPlugin implements IModPlugin {
 @Override public ResourceLocation getPluginUid(){return ResourceLocation.fromNamespaceAndPath(dev.mmcrextra.MMCRExtra.MOD_ID,"mmcr_conditions");}
 @Override public void registerIngredients(IModIngredientRegistration registration){dev.mmcrextra.client.CoreRequirementJei.register();}
 @Override public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){if(dev.mmcrextra.Integrations.has("ae2","thaumaturge","thaumicenergistics_ce","ae2jeiintegration"))dev.mmcrextra.client.NativeAspectConverter.register(runtime);}
}
