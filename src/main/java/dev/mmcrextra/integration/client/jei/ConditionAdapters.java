package dev.mmcrextra.integration.client.jei;

import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.CoreRequirement;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.resources.ResourceLocation;
import java.util.Optional;

/** Bridge between MMCR requirements and independent JEI-only values. */
public final class ConditionAdapters {
    private ConditionAdapters() {}
    public static void register() {
        JeiIngredientAdapterRegistry.register(new Adapter("biome"));
        JeiIngredientAdapterRegistry.register(new Adapter("radiation"));
    }
    private record Adapter(String family) implements JeiIngredientAdapter {
        public ResourceLocation typeId() { return ResourceLocation.fromNamespaceAndPath("eotp_core", family); }
        public IIngredientType<?> ingredientType() { return family.equals("biome") ? MmcrConditionJeiPlugin.BIOMES : MmcrConditionJeiPlugin.RADIATION; }
        public Optional<JeiDisplayEntry> display(RecipeIoEntry entry) {
            if (!(entry.value() instanceof CoreRequirement requirement)) return Optional.empty();
            Object value = family.equals("biome") ? new BiomeConditionIngredient(requirement.key())
                    : new RadiationConditionIngredient(requirement.minimum(), requirement.maximum());
            // INPUT chooses the native layout's left region. MMCR renders generic slots as RENDER_ONLY;
            // transferable=false excludes conditions from actual ingredients and pattern transfer.
            return Optional.of(new JeiDisplayEntry(RecipeIngredientRole.INPUT, typeId(), ingredientType(), value, 0, 1, null, false));
        }
        public Optional<IRecipeTransferHandler<?, ?>> transferHandler() { return Optional.empty(); }
    }
}
