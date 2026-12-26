package dev.mmcrextra.botania;

import cn.howxu.mmcr.compat.botania.BotaniaBridge;
import cn.howxu.mmcr.compat.botania.client.ManaPortAppearance;
import cn.howxu.mmcr.registry.ModBlockEntities;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import velrondevs.botania.api.BotaniaAPIClient;
import velrondevs.botania.api.BotaniaClientCapabilities;
import velrondevs.botania.api.block.WandHUD;
import velrondevs.botania.client.core.helper.RenderHelper;
import velrondevs.botania.client.gui.HUDHandler;
import velrondevs.botania.common.item.ManaTabletItem;
import velrondevs.botania.registry.BotaniaItems;

public final class RevivedClient {
    private RevivedClient() {}
    @SuppressWarnings("unchecked")
    public static boolean register(Object event) {
        if (!(BotaniaBridge.get() instanceof RevivedBridge bridge)) return false;
        for (var kind : bridge.portKinds()) {
            var type = (BlockEntityType<RevivedPool>)(BlockEntityType<?>)ModBlockEntities.BES.get(kind.id()).get();
            if (event instanceof EntityRenderersEvent.RegisterRenderers renderers) {
                renderers.registerBlockEntityRenderer(type, ctx -> new Water());
            } else if (event instanceof RegisterCapabilitiesEvent capabilities) {
                capabilities.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD, type, (port, side) -> new Display(port));
            } else return false;
        }
        return true;
    }

    private static final class Water implements BlockEntityRenderer<RevivedPool> {
        @Override public void render(RevivedPool pool, float tick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (pool.stored() == 0) return;
            var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ManaPortAppearance.manaTexture());
            pose.pushPose();
            try {
                pose.translate(0, .126F + .3115F * pool.stored() / pool.getMaxMana(), 0);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                RenderHelper.renderIconCropped(pose, buffers.getBuffer(RenderHelper.MANA_POOL_WATER), 2, 2, 14, 14,
                        sprite, 0xffffff, 1F, light);
            } finally {
                pose.popPose();
            }
        }
    }

    private record Display(RevivedPool pool) implements WandHUD {
        @Override public void renderHUD(GuiGraphics gui, Minecraft game) {
            var icon = new ItemStack(pool.getBlockState().getBlock());
            var text = icon.getHoverName().getString();
            int x = gui.guiWidth()/2, y = gui.guiHeight()/2;
            int half = 2 + Math.max(102, game.font.width(text))/2;
            RenderHelper.renderHUDBox(gui, x-half, y+8, x+half, y+48);
            BotaniaAPIClient.instance().drawSimpleManaHUD(gui, 0x0095ff, pool.stored(), pool.getMaxMana(), text);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            try {
                RenderHelper.drawTexturedModalRect(gui, HUDHandler.manaBar, x-11, y+30, pool.isOutputtingPower() ? 22 : 0, 38, 22, 15);
                var tablet = new ItemStack(BotaniaItems.manaTablet);
                ManaTabletItem.setStackCreative(tablet);
                gui.renderItem(tablet, x-31, y+30);
                gui.renderItem(icon, x+15, y+30);
            } finally {
                RenderSystem.setShaderColor(1,1,1,1);
                RenderSystem.disableBlend();
            }
        }
    }
}
