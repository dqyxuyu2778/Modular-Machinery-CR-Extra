package dev.mmcrextra.client;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import appeng.api.stacks.GenericStack;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.runtime.IJeiRuntime;
import tamaized.ae2jeiintegration.api.integrations.jei.*;
import thaumicenergistics_ce.integration.ae2.AEssentiaKey;
/** Only the missing ingredient conversion; AE's own ghost-slot transport remains unchanged. */
public record NativeAspectConverter(IIngredientType<AspectInstance> type) implements IngredientConverter<AspectInstance> {
 public static void register(IJeiRuntime runtime){runtime.getIngredientManager().getIngredientTypeChecked(AspectInstance.class).ifPresent(t->IngredientConverters.register(new NativeAspectConverter(t)));}
 public IIngredientType<AspectInstance> getIngredientType(){return type;}
 public GenericStack getStackFromIngredient(AspectInstance a){return new GenericStack(AEssentiaKey.of(a.aspect()),1);}
 public AspectInstance getIngredientFromStack(GenericStack stack){return stack.what() instanceof AEssentiaKey a&&a.resolveAspect()!=null?new AspectInstance(a.resolveAspect(),(int)Math.clamp(stack.amount(),1,Integer.MAX_VALUE)):null;}
}
