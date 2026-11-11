package dev.mmcrextra.integration.client.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.*;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IModIngredientRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import java.util.List;

/** Standalone MMCR display ingredients: no AE2 or biome-storage dependencies. */
@JeiPlugin
public final class MmcrConditionJeiPlugin implements IModPlugin {
    public static final IIngredientType<BiomeConditionIngredient> BIOMES = () -> BiomeConditionIngredient.class;
    public static final IIngredientType<RadiationConditionIngredient> RADIATION = () -> RadiationConditionIngredient.class;
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(dev.mmcrextra.MMCRExtra.MOD_ID, path); }
    @Override public ResourceLocation getPluginUid() { return id("mmcr_conditions"); }
    @Override public void registerIngredients(IModIngredientRegistration registration) {
        // Register the types, but no browsing-list entries: conditions appear only inside recipes.
        registration.register(BIOMES, List.of(), new BiomeHelper(), new BiomeRenderer(), BiomeConditionIngredient.CODEC);
        registration.register(RADIATION, List.of(), new RadiationHelper(), new RadiationRenderer(), RadiationConditionIngredient.CODEC);
        ConditionAdapters.register();

        
        dev.mmcrextra.client.CoreRequirementJei.register();
    }
    @Override public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){if(dev.mmcrextra.Integrations.has("ae2","thaumaturge","thaumicenergistics_ce","ae2jeiintegration"))dev.mmcrextra.client.NativeAspectConverter.register(runtime);}
    private static final class BiomeHelper implements IIngredientHelper<BiomeConditionIngredient> {
        public IIngredientType<BiomeConditionIngredient> getIngredientType() { return BIOMES; }
        public String getDisplayName(BiomeConditionIngredient value) { return Component.translatable("jei.mmcr_extra.condition.biome", value.name()).getString(); }
        public String getUniqueId(BiomeConditionIngredient value, UidContext context) { return "mmcr_extra:mmcr_condition/biome/" + value.biome(); }
        public ResourceLocation getResourceLocation(BiomeConditionIngredient value) { return id("mmcr_condition/biome/" + value.biome().getNamespace() + "/" + value.biome().getPath()); }
        public BiomeConditionIngredient copyIngredient(BiomeConditionIngredient value) { return value; }
        public String getErrorInfo(BiomeConditionIngredient value) { return String.valueOf(value); }
    }
    private static final class RadiationHelper implements IIngredientHelper<RadiationConditionIngredient> {
        public IIngredientType<RadiationConditionIngredient> getIngredientType() { return RADIATION; }
        public String getDisplayName(RadiationConditionIngredient value) { return value.description().getString(); }
        public String getUniqueId(RadiationConditionIngredient value, UidContext context) { return "mmcr_extra:mmcr_condition/radiation/" + Double.toHexString(value.minimum()) + "/" + Double.toHexString(value.maximum()); }
        public ResourceLocation getResourceLocation(RadiationConditionIngredient value) { return id("mmcr_condition/radiation"); }
        public RadiationConditionIngredient copyIngredient(RadiationConditionIngredient value) { return value; }
        public String getErrorInfo(RadiationConditionIngredient value) { return String.valueOf(value); }
    }
    private static final class BiomeRenderer implements IIngredientRenderer<BiomeConditionIngredient> {
        public void render(GuiGraphics graphics, BiomeConditionIngredient value) {
            graphics.renderItem(Items.GRASS_BLOCK.getDefaultInstance(), 0, 0);
        }
        public List<Component> getTooltip(BiomeConditionIngredient value, TooltipFlag flag) {
            return List.of(Component.translatable("jei.mmcr_extra.condition.biome", value.name()),
                    Component.literal(value.biome().toString()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
    private static final class RadiationRenderer implements IIngredientRenderer<RadiationConditionIngredient> {
        public void render(GuiGraphics graphics, RadiationConditionIngredient value) {
            // Optional native icon lookup; the ingredient itself has no NuclearCraft API dependency.
            var icon = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("nuclearcraftneohaul", "radiation_badge"));
            graphics.renderItem((icon == Items.AIR ? Items.YELLOW_DYE : icon).getDefaultInstance(), 0, 0);
        }
        public List<Component> getTooltip(RadiationConditionIngredient value, TooltipFlag flag) { return List.of(value.description()); }
    }
}
