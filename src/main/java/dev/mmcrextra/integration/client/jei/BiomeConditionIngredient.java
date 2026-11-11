package dev.mmcrextra.integration.client.jei;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.Objects;

/** A recipe condition, independent of AE keys, biome storage and physical items. */
public record BiomeConditionIngredient(ResourceLocation biome) implements ExtraJeiIngredient {
    public static final Codec<BiomeConditionIngredient> CODEC = ResourceLocation.CODEC
            .xmap(BiomeConditionIngredient::new, BiomeConditionIngredient::biome);
    public BiomeConditionIngredient { Objects.requireNonNull(biome); }
    public Component name() {
        String fallback = java.util.Arrays.stream(biome.getPath().replace('/', '_').split("_"))
                .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                .collect(java.util.stream.Collectors.joining(" "));
        return Component.translatableWithFallback("biome." + biome.getNamespace() + "."
                + biome.getPath().replace('/', '.'), fallback);
    }
 public void addTo(mezz.jei.api.gui.builder.IRecipeSlotBuilder slot){slot.addIngredient(MmcrConditionJeiPlugin.BIOMES,this);}
}
