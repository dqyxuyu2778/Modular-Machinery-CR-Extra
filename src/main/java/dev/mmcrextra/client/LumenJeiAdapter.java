package dev.mmcrextra.client;
import cn.howxu.mmcr.compat.jei.*;
import java.util.*;
public final class LumenJeiAdapter implements JeiIngredientAdapter {
 public static void register(){JeiIngredientAdapterRegistry.register(new LumenJeiAdapter());}
 public net.minecraft.resources.ResourceLocation typeId(){return dev.mmcrextra.MMCRExtra.id("lumen");}
 public mezz.jei.api.ingredients.IIngredientType<?> ingredientType(){return hellfirepvp.astralsorcery.common.integration.jei.ingredient.LumenIngredientType.INSTANCE;}
 public Optional<JeiDisplayEntry> display(RecipeIoEntry entry){if(!(entry.value() instanceof dev.mmcrextra.integration.CoreRequirement r))return Optional.empty();Object value=hellfirepvp.astralsorcery.common.lumen.LumenStack.of(hellfirepvp.astralsorcery.common.lib.RegistriesAS.REGISTRY_LUMEN.get(r.key()),(int)r.amount());return Optional.of(new JeiDisplayEntry(entry.role(),typeId(),ingredientType(),value,(int)r.amount(),1,null,false));}
 public Optional<mezz.jei.api.recipe.transfer.IRecipeTransferHandler<?,?>> transferHandler(){return Optional.empty();}
}
