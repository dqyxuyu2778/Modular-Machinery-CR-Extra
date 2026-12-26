package dev.mmcrextra.client;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.CoreRequirement;
import sirttas.elementalcraft.api.element.ElementType;
import sirttas.elementalcraft.interaction.jei.ingredient.ECIngredientTypes;
import sirttas.elementalcraft.interaction.jei.ingredient.element.IngredientElementType;
import java.util.Optional;
/** Native JEI element ingredient, rendered by ElementalCraft itself. */
public final class ElementJeiAdapter implements JeiIngredientAdapter {
 private static final ElementJeiAdapter INSTANCE = new ElementJeiAdapter();
 public static void register(){JeiIngredientAdapterRegistry.register(INSTANCE);}
 public net.minecraft.resources.ResourceLocation typeId(){return dev.mmcrextra.MMCRExtra.extraId("element");}
 public mezz.jei.api.ingredients.IIngredientType<?> ingredientType(){return ECIngredientTypes.ELEMENT;}
 public Optional<JeiDisplayEntry> display(RecipeIoEntry entry){if(!(entry.value() instanceof CoreRequirement r)||!r.key().getNamespace().equals("elementalcraft"))return Optional.empty();var type=ElementType.byName(r.key().getPath());if(type==null||type==ElementType.NONE)return Optional.empty();var value=new IngredientElementType(type,IngredientElementType.getGaugeValue((int)r.amount()));return Optional.of(new JeiDisplayEntry(entry.role(),typeId(),ingredientType(),value,(int)r.amount(),1,null,false));}
 public Optional<mezz.jei.api.recipe.transfer.IRecipeTransferHandler<?,?>> transferHandler(){return Optional.empty();}
 @Override public SlotStyle slotStyle() { return new SlotStyle(3, null, true, false); }
}
