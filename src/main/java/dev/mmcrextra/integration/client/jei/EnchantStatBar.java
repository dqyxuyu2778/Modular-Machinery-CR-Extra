package dev.mmcrextra.integration.client.jei;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.mmcrextra.api.enchant.EnchantText;
import dev.mmcrextra.api.enchant.IndustrialEnchanting;
import dev.mmcrextra.api.enchant.StatRange;
import dev.mmcrextra.integration.apotheosis.ApotheosisStat;
import dev.shadowsoffire.apothic_enchanting.compat.InfusionRecipeCategory;
import dev.shadowsoffire.apothic_enchanting.util.TooltipUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** Apothic Enchanting's 170x10 JEI row, also used by CEI and the compact MMCR layouts. */
public final class EnchantStatBar {
    public static final int WIDTH = 170, HEIGHT = 10;
    private static final ApotheosisStat[] STATS = {ApotheosisStat.ETERNA, ApotheosisStat.QUANTA, ApotheosisStat.ARCANA};
    private static final int[] COLORS = {4044093, 16536660, 11010216};
    private static final ChatFormatting[] STYLES = {ChatFormatting.GREEN, ChatFormatting.RED, ChatFormatting.DARK_PURPLE};
    private static final ResourceLocation TINTABLE = ResourceLocation.fromNamespaceAndPath("mmcr_extra", "dynamic/jei/enchant_bar");

    private EnchantStatBar() {}

    // Load a private copy through TextureManager, so packs and F3+T replace both views together.
    // The green channel contains the native Eterna highlights, outline and shadows. Preserve alpha.
    private static final class TintableTexture extends SimpleTexture {
        TintableTexture() { super(InfusionRecipeCategory.TEXTURES); }
        @Override protected TextureImage getTextureImage(ResourceManager resources) {
            var image = super.getTextureImage(resources);
            try {
                image.getImage().applyToAllPixels(pixel -> (pixel & 0xff000000) | ((pixel >>> 8) & 255) * 0x010101);
                return image;
            } catch (IOException failure) {
                return new TextureImage(failure);
            }
        }
    }

    private static int nativeIndex(ResourceLocation id) {
        if (id.equals(IndustrialEnchanting.ETERNA)) return 0;
        if (id.equals(IndustrialEnchanting.QUANTA)) return 1;
        return id.equals(IndustrialEnchanting.ARCANA) ? 2 : -1;
    }

    /** Normalize display only. A null side is unbounded; -1 is a real value for industrial stats. */
    static float percent(double value, double start, double end) {
        if (start == end) return 100F;
        if (value <= start) return 0F;
        if (value >= end) return 100F;
        double width = end - start;
        if (Double.isInfinite(width)) return (float) ((value / 2 - start / 2) / (end / 2 - start / 2) * 100);
        return (float) ((value - start) / width * 100);
    }

    public static void draw(GuiGraphics gui, ResourceLocation id, StatRange range, int x, int y) {
        int nativeRow = nativeIndex(id);
        int row = Math.max(0, nativeRow);
        var def = IndustrialEnchanting.client().definition(id);
        boolean known = def != null;
        var texture = InfusionRecipeCategory.TEXTURES;
        int rgb;
        if (nativeRow < 0) {
            var manager = Minecraft.getInstance().getTextureManager();
            if (manager.getTexture(TINTABLE, null) == null) manager.register(TINTABLE, new TintableTexture());
            texture = TINTABLE;
            rgb = known ? def.color() : 0xe86759;
        } else rgb = COLORS[nativeRow];

        int low = 0, band = 0;
        if (known && (range.min() == null || range.min() <= def.max())
                && (range.max() == null || range.max() >= def.min())) {
            float floor = range.min() == null ? 0 : percent(range.min(), def.min(), def.max());
            low = InfusionRecipeCategory.getBarLength(floor);
            if (range.max() != null) {
                float ceiling = percent(range.max(), def.min(), def.max());
                band = InfusionRecipeCategory.getBarLength(ceiling - floor);
            }
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (nativeRow < 0) gui.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, 1);
        try {
            // The source sheet has an opaque GUI background. Clip the gem and trough to their silhouettes.
            int v = 25 + row * 10;
            gui.blit(texture, x+7, y+1, 7, v+1, 3, 1, 256, 256);
            gui.blit(texture, x+6, y+2, 6, v+2, 5, 1, 256, 256);
            gui.blit(texture, x+5, y+3, 5, v+3, 7, 3, 256, 256);
            gui.blit(texture, x+6, y+6, 6, v+6, 5, 1, 256, 256);
            gui.blit(texture, x+7, y+7, 7, v+7, 3, 1, 256, 256);
            gui.blit(texture, x+57, y+2, 57, v+2, 108, 1, 256, 256);
            gui.blit(texture, x+56, y+3, 56, v+3, 110, 3, 256, 256);
            gui.blit(texture, x+57, y+6, 57, v+6, 108, 1, 256, 256);
            if (low > 0) gui.blit(texture, x+56, y+2, 0, 56+row*5, low, 5, 256, 256);
            if (band > 0) gui.blit(texture, x+56+low, y+2, low, 90+row*5, band, 5, 256, 256);
        } finally {
            if (nativeRow < 0) gui.setColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
        }
        var font = Minecraft.getInstance().font;
        String title = (nativeRow < 0 ? EnchantText.name(id) : STATS[row].displayName()).getString();
        if (font.width(title) > 38) title = font.plainSubstrByWidth(title, 38 - font.width("…")) + "…";
        gui.drawString(font, title, x+16, y+1, nativeRow < 0 ? labelOnGray(rgb) : rgb, false);
    }

    // Light pastel labels lose their silhouette on JEI's gray panels. Shade the text only.
    // Keep the configured hue and the original gem, bar and dark-tooltip colours intact.
    static int labelOnGray(int rgb) {
        int luma = 54 * (rgb >> 16 & 255) + 183 * (rgb >> 8 & 255) + 19 * (rgb & 255);
        return luma >= 136 * 256 ? (rgb & 0xfefefe) >>> 1 : rgb;
    }

    public static void fit(GuiGraphics gui, ResourceLocation id, StatRange range, int x, int y, int width) {
        float scale = Math.min(1F, width / (float) WIDTH);
        gui.pose().pushPose();
        try {
            gui.pose().translate(x, y, 0);
            gui.pose().scale(scale, scale, 1F);
            draw(gui, id, range, 0, 0);
        } finally { gui.pose().popPose(); }
    }

    public static List<Component> tooltip(ResourceLocation id, StatRange range) {
        int row = nativeIndex(id);
        if (row < 0) return List.of(EnchantText.required(id, range));
        var result = new ArrayList<Component>(3);
        result.add(STATS[row].displayName().copy().withStyle(STYLES[row]));
        String key = row == 0 ? "eterna" : "percent";
        if (range.min() != null && range.min().equals(range.max())) {
            result.add(limit(key+"_exact", id, range.min()));
        } else {
            if (range.min() != null) result.add(limit(key+"_at_least", id, range.min()));
            if (range.max() != null) result.add(limit(key+"_at_most", id, range.max()));
        }
        return List.copyOf(result);
    }

    private static Component limit(String translation, ResourceLocation id, double value) {
        String number = EnchantText.bound(id, value).getString();
        if (number.endsWith("%")) number = number.substring(0, number.length()-1);
        return TooltipUtil.lang("info", translation, number, 100).withStyle(ChatFormatting.GRAY);
    }
}
