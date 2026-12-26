package dev.mmcrextra.client;

import cn.howxu.mmcr.compat.jei.JeiDisplayEntry;
import cn.howxu.mmcr.compat.jei.JeiIngredientAdapter;
import cn.howxu.mmcr.compat.jei.JeiIngredientAdapterRegistry;
import cn.howxu.mmcr.compat.jei.RecipeIoEntry;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.CoreRequirement;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The output slot shows a cast. Its render-only scroll supplies the original Iron's hover lines. */
public final class SpellJeiAdapter implements JeiIngredientAdapter {
    private static final SpellJeiAdapter INSTANCE = new SpellJeiAdapter();
    public static void register() { JeiIngredientAdapterRegistry.register(INSTANCE); }

    @Override public ResourceLocation typeId() { return MMCRExtra.id("spell"); }
    @Override public IIngredientType<?> ingredientType() { return VanillaTypes.ITEM_STACK; }
    @Override public SlotStyle slotStyle() { return new SlotStyle(3, null, false, false); }

    @Override public Optional<JeiDisplayEntry> display(RecipeIoEntry entry) {
        if (!(entry.value() instanceof CoreRequirement r)) return Optional.empty();
        var spell = SpellRegistry.getSpell(r.key().toString());
        if (spell == null || spell == SpellRegistry.none()) return Optional.empty();
        var scroll = new ItemStack(ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(spell, r.spellLevel(), scroll);
        var renderer = new SpellIcon(spell.getSpellIconResource());
        return Optional.of(new JeiDisplayEntry(entry.role(), typeId(), ingredientType(), scroll, 1, entry.chance(), renderer, false));
    }

    @Override public Optional<IRecipeTransferHandler<?, ?>> transferHandler() { return Optional.empty(); }

    private record SpellIcon(ResourceLocation texture) implements IIngredientRenderer<ItemStack> {
        @Override public void render(GuiGraphics graphics, ItemStack stack) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            try {
                graphics.blit(texture, 0, 0, 0, 0, 16, 16, 16, 16);
            } finally {
                RenderSystem.disableBlend();
            }
        }

        // Same path as JEI's ItemStackRenderer. Scroll.appendHoverText delegates to
        // TooltipsUtils.formatScrollTooltip using the current player and spell data.
        @Override public List<Component> getTooltip(ItemStack scroll, Item.TooltipContext context,
                                                     Player player, TooltipFlag flags) {
            return scroll.getTooltipLines(context, player, flags);
        }

        // JEI 19 still requires the legacy entry point.
        @Override @SuppressWarnings("removal")
        public List<Component> getTooltip(ItemStack scroll, TooltipFlag flags) {
            var minecraft = Minecraft.getInstance();
            return getTooltip(scroll, Item.TooltipContext.of(minecraft.level), minecraft.player, flags);
        }
    }
}
