package dev.mmcrextra.integration.client.jei;

import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.compat.jei.RecipeDetails;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.mmcrextra.integration.aura.AuraRequirement;
import dev.mmcrextra.integration.aura.AuraRequirement.Pool;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;

/** One native MMCR detail row, even when both ambient pools are consumed. No inventory slots. */
public final class AuraJei {
    private static final ResourceLocation HUD = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/gui/hud.png");
    private static final int STEP = 69, CELL = 65;
    private static final float SCALE = 0.85f;

    private AuraJei() {}

    static RecipeDetails.Row row(List<? extends MachineRequirement> requirements) {
        long vis = 0, flux = 0;
        for (var requirement : requirements) {
            if (requirement instanceof AuraRequirement r) {
                if (r.pool() == Pool.VIS) vis += r.amount();
                else flux += r.amount();
            }
        }
        if (vis == 0 && flux == 0) return null;
        var tips = new ArrayList<Component>(6);
        var label = Component.empty();
        if (vis > 0) {
            add(tips, "vis", vis, 0xe0ccff);
            label.append(Component.translatable("jei.mmcr_extra.aura.vis")).append(" " + vis);
        }
        if (flux > 0) {
            add(tips, "flux", flux, 0xde99ff);
            if (vis > 0) label.append("  ");
            label.append(Component.translatable("jei.mmcr_extra.aura.flux")).append(" " + flux);
        }
        return new RecipeDetails.Row(label, null, tips, new Bars(vis, flux));
    }

    private static void add(List<Component> out, String id, long amount, int color) {
        out.add(Component.translatable("block.mmcr_extra.mmcr_" + id + "_input"));
        out.add(Component.translatable("jei.mmcr_extra.aura.cost." + id, Long.toString(amount)).withColor(color));
        out.add(Component.translatable("jei.mmcr_extra.aura.chunk").withStyle(ChatFormatting.GRAY));
    }

    private static boolean cell(List<Component> tips, int offset, String kind) {
        return tips.size() >= offset + 3
                && tips.get(offset).getContents() instanceof TranslatableContents name
                && tips.get(offset + 1).getContents() instanceof TranslatableContents cost
                && name.getKey().equals("block.mmcr_extra.mmcr_" + kind + "_input")
                && cost.getKey().equals("jei.mmcr_extra.aura.cost." + kind);
    }

    // FixedRecipePage rewraps the detail rows. Match our own untranslated keys in either layout.
    public static List<Component> at(List<Component> tips, double localX) {
        boolean vis = cell(tips, 0, "vis");
        if (!vis && !cell(tips, 0, "flux")) return tips;
        boolean both = vis && cell(tips, 3, "flux");
        int tail = both ? 6 : 3;
        int first = localX >= 0 && localX < CELL ? 0
                : both && localX >= STEP && localX < STEP + CELL ? 3 : -1;
        if (first < 0) return tips.subList(tail, tips.size());
        if (tips.size() == tail) return tips.subList(first, first + 3);
        // Preserve MMCR Extra's condensed metadata when the page has no more text rows.
        var result = new ArrayList<>(tips.subList(first, first + 3));
        result.addAll(tips.subList(tail, tips.size()));
        return result;
    }

    record Bars(long vis, long flux) implements RecipeDetails.Renderer {
        @Override public void draw(GuiGraphics g, int x, int y, int width) {
            var pose = g.pose();
            pose.pushPose();
            try {
                pose.translate(x, y, 0);
                // MMCR passes both fixed and variable rows in 0.85-scaled font space.
                pose.scale(1f / SCALE, 1f / SCALE, 1);
                if (vis > 0) drawCell(g, 0, vis, true, width * SCALE);
                if (flux > 0) drawCell(g, vis > 0 ? STEP : 0, flux, false, width * SCALE);
            } finally {
                pose.popPose();
            }
        }
    }

    private static void drawCell(GuiGraphics g, int left, long cost, boolean vis, float right) {
        var mc = Minecraft.getInstance();
        var name = Component.translatable(vis ? "jei.mmcr_extra.aura.vis" : "jei.mmcr_extra.aura.flux");
        float width = Math.min(CELL, right - left);
        String number = Long.toString(cost);
        // Keep ordinary costs at full label size. Shorten only the tube for larger quantities.
        float tubeEnd = Math.max(30, Math.min(47, width - 2 - mc.font.width(number) * SCALE));
        text(g, left, name, 16, 0x403e53);
        tube(g, left + 17, tubeEnd - 17, vis, mc.level == null ? 0L : mc.level.getGameTime());
        text(g, left + tubeEnd + 2, Component.literal(number), width - tubeEnd - 2, vis ? 0x42305f : 0x442748);
    }

    private static void text(GuiGraphics g, float x, Component text, float width, int color) {
        if (width <= 0) return;
        var font = Minecraft.getInstance().font;
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, 0, 0);
            pose.scale(Math.min(SCALE, width / Math.max(1, font.width(text))), SCALE, 1);
            g.drawString(font, text, 0, 0, color, false);
        } finally {
            pose.popPose();
        }
    }

    // The original Thaumaturge glass sleeve, fill and counter-scrolling shimmer strips.
    private static void tube(GuiGraphics g, int x, float width, boolean vis, long tick) {
        var pose = g.pose();
        float[] before = RenderSystem.getShaderColor();
        float r = before[0], green = before[1], b = before[2], a = before[3];
        boolean blend = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        pose.pushPose();
        try {
            pose.translate(x, 8, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-90f));
            pose.scale(0.5f, width / 80, 1);
            if (!blend) RenderSystem.enableBlend();
            if (vis) RenderSystem.setShaderColor(199/255f, 166/255f, 238/255f, 1);
            else RenderSystem.setShaderColor(75/255f, 37/255f, 89/255f, 1);
            g.blit(HUD, 4, 9, 88, 56, 8, 64, 256, 256);
            int u = vis ? 96 : 104;
            int offset = Math.floorMod((long) (tick * (vis ? 0.55 : -0.30)), 128);
            int first = Math.min(64, 128 - offset);
            if (vis) RenderSystem.setShaderColor(1, 244/255f, 1, 92/255f);
            else RenderSystem.setShaderColor(179/255f, 123/255f, 1, 112/255f);
            g.blit(HUD, 4, 9, u, 56 + offset, 8, first, 256, 256);
            if (first < 64) g.blit(HUD, 4, 9 + first, u, 56, 8, 64 - first, 256, 256);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            g.blit(HUD, 0, 0, 72, 48, 16, 80, 256, 256);
        } finally {
            RenderSystem.setShaderColor(r, green, b, a);
            if (!blend) RenderSystem.disableBlend();
            pose.popPose();
        }
    }
}
