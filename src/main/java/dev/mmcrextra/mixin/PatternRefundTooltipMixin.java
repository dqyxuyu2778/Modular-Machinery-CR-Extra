package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.appliedenergistics2.loaded.client.PatternInterfaceScreen;
import dev.mmcrextra.pattern.ExtraPatternMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets="cn.howxu.mmcr.compat.appliedenergistics2.loaded.client.PatternRefundButton",remap=false)
public abstract class PatternRefundTooltipMixin {
    @Inject(method="getTooltipMessage",at=@At("RETURN"),cancellable=true)
    private void extra$balances(CallbackInfoReturnable<List<Component>> cir) {
        if (!(Minecraft.getInstance().screen instanceof PatternInterfaceScreen screen)) return;
        var state=ExtraPatternMenu.of(screen.getMenu());
        if (state==null || !state.buffered()) return;
        var lines=new ArrayList<Component>();
        lines.add(Component.translatable("gui.mmcr_extra.return_buffer"));
        lines.add(Component.translatable("gui.mmcr_extra.queued",state.local()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.mmcr_extra.hosted",state.hosted()).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("gui.mmcr_extra.running",state.running()).withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable("gui.mmcr_extra.refunding",state.returning()).withStyle(ChatFormatting.GOLD));
        if (state.unreadable()) lines.add(Component.translatable("gui.mmcr_extra.unreadable").withStyle(ChatFormatting.RED));
        cir.setReturnValue(lines);
    }
}
