package dev.mmcrextra.api.enchant;

import java.math.BigDecimal;
import java.util.HashMap;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid="mmcr_extra", value=Dist.CLIENT)
public final class EnchantClient {
    private EnchantClient() {}

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        IndustrialEnchanting.client = IndustrialEnchanting.EMPTY;
    }

    @SubscribeEvent public static void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (!(stack.getItem() instanceof BlockItem item)) return;
        var data = IndustrialEnchanting.client();
        var providers = data.providers(item.getBlock());
        if (providers.isEmpty() && !data.dynamicBlock(item.getBlock())) return;
        var state = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .apply(item.getBlock().defaultBlockState());
        var sums = new HashMap<ResourceLocation,BigDecimal>();
        boolean conditional = data.dynamicBlock(item.getBlock());
        for (var source : providers) {
            if (!source.selector().matches(state,null)) { conditional = true; continue; }
            source.stats().forEach((id,v) -> sums.merge(id,BigDecimal.valueOf(v),BigDecimal::add));
        }
        var lines = event.getToolTip();
        var order = EnchantText.ordered(sums.keySet());
        int size = Math.min(order.size(), Screen.hasShiftDown() ? 7 : 3);
        int pages = size == 0 ? 1 : (order.size() + size - 1) / size;
        int page = pages == 1 ? 0 : (int)(net.minecraft.Util.getMillis() / 2500L % pages);
        for (int i = page * size; i < Math.min(order.size(),(page + 1) * size); i++) {
            var id = order.get(i);
            double n = sums.get(id).doubleValue();
            if (Double.isFinite(n))
                lines.add(EnchantText.name(id).append(n >= 0 ? " +" : " ").append(EnchantText.value(id,n)));
        }
        if (pages > 1) lines.add(Component.translatable("mmcr_extra.enchant.industrial_page",page + 1,pages).withColor(0xaaaaaa));
        if (conditional) lines.add(Component.translatable("mmcr_extra.enchant.dynamic").withColor(0xaaaaaa));
    }
}
