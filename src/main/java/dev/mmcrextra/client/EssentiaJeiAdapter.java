package dev.mmcrextra.client;
import cn.howxu.mmcr.compat.jei.*;
import java.util.*;
public final class EssentiaJeiAdapter implements JeiIngredientAdapter {
 public static void register(){JeiIngredientAdapterRegistry.register(new EssentiaJeiAdapter());}
 public net.minecraft.resources.ResourceLocation typeId(){return dev.mmcrextra.MMCRExtra.id("essentia");}
 public mezz.jei.api.ingredients.IIngredientType<?> ingredientType(){return com.leclowndu93150.thaumaturge.compat.jei.ingredient.AspectIngredientType.INSTANCE;}
 public Optional<JeiDisplayEntry> display(RecipeIoEntry entry){if(!(entry.value() instanceof dev.mmcrextra.integration.CoreRequirement r))return Optional.empty();var level=net.minecraft.client.Minecraft.getInstance().level;if(level==null)return java.util.Optional.empty();var aspect=dev.mmcrextra.integration.essentia.EssentiaPort.aspect(level.registryAccess(),r.key());if(aspect==null)return java.util.Optional.empty();Object value=new com.leclowndu93150.thaumaturge.api.aspect.AspectInstance(aspect,(int)r.amount());return Optional.of(new JeiDisplayEntry(entry.role(),typeId(),ingredientType(),value,(int)r.amount(),1,null,false));}
 public Optional<mezz.jei.api.recipe.transfer.IRecipeTransferHandler<?,?>> transferHandler(){return Optional.empty();}
}
