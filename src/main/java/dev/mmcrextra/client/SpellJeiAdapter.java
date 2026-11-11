package dev.mmcrextra.client;
import cn.howxu.mmcr.compat.jei.*;
import java.util.*;
public final class SpellJeiAdapter implements JeiIngredientAdapter {
 public static void register(){JeiIngredientAdapterRegistry.register(new SpellJeiAdapter());}
 public net.minecraft.resources.ResourceLocation typeId(){return dev.mmcrextra.MMCRExtra.id("spell");}
 public mezz.jei.api.ingredients.IIngredientType<?> ingredientType(){return null;}
 public Optional<JeiDisplayEntry> display(RecipeIoEntry entry){if(!(entry.value() instanceof dev.mmcrextra.integration.CoreRequirement r))return Optional.empty();Object value=net.minecraft.network.chat.Component.translatable("spell."+r.key().toString().replace(':','.')).append(" "+r.spellLevel());return Optional.of(new JeiDisplayEntry(entry.role(),typeId(),ingredientType(),value,(int)r.amount(),1,null,false));}
 public Optional<mezz.jei.api.recipe.transfer.IRecipeTransferHandler<?,?>> transferHandler(){return Optional.empty();}
}
