package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.requirement.EnvironmentCondition;
import cn.howxu.mmcr.api.recipe.requirement.PositionRequirement;
import cn.howxu.mmcr.compat.jei.recipe.EnvironmentRecipeLine;
import cn.howxu.mmcr.compat.jei.recipe.RecipeText;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import dev.mmcrextra.botania.PortalCondition;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import velrondevs.botania.registry.BotaniaBlocks;

/** 0.2.6 hard-casts any unknown environment condition to weather. Keep the condition intact
 * and use the simple single-line branch only for local construction of a portal label. */
@Mixin(value=EnvironmentRecipeLine.class,remap=false)
abstract class RevivedPortalLineMixin {
    @Shadow @Final private EnvironmentCondition condition;
    @Shadow @Final @Mutable private Component label;
    @Shadow @Final @Mutable private List<Component> hints;
    @Shadow private List<ResourceLocation> icons;

    @ModifyVariable(method="<init>",at=@At(value="FIELD",opcode=Opcodes.PUTFIELD,shift=At.Shift.AFTER,
            target="Lcn/howxu/mmcr/compat/jei/recipe/EnvironmentRecipeLine;condition:Lcn/howxu/mmcr/api/recipe/requirement/EnvironmentCondition;"),
            argsOnly=true,ordinal=0)
    private EnvironmentCondition mmcrExtra$plainLine(EnvironmentCondition local) {
        return local instanceof PortalCondition ? PositionRequirement.of("[0,0]",null,null) : local;
    }
    @Inject(method="<init>",at=@At("RETURN"))
    private void mmcrExtra$describe(EnvironmentCondition ignored,CallbackInfo ci) {
        if (!(condition instanceof PortalCondition portal)) return;
        icons = List.of();
        label = Component.translatable("jei.mmcr_extra.alfheim.open");
        hints = List.of(BotaniaBlocks.alfPortal.getName(),
                Component.translatable("jei.mmcr_extra.alfheim.radius",portal.radius()).withStyle(ChatFormatting.AQUA),
                Component.translatable(portal.continuous() ? "jei.mmcr_extra.alfheim.keep" : "jei.mmcr_extra.alfheim.start")
                        .withStyle(ChatFormatting.GREEN));
    }
    @Inject(method="tooltip",at=@At("HEAD"),cancellable=true)
    private void mmcrExtra$hint(boolean shift,ClientPacketListener client,CallbackInfoReturnable<List<Component>> cir) {
        if (condition instanceof PortalCondition) cir.setReturnValue(hints);
    }
    // In fixed pages MMCR invokes the line's renderer directly, bypassing drawBig.
    // Keep the existing row and its tooltip for both layouts.
    @Inject(method="drawBig",at=@At("HEAD"),cancellable=true)
    private void mmcrExtra$largeLine(GuiGraphics gui,int x,int y,int width,CallbackInfo ci) {
        if (!(condition instanceof PortalCondition)) return;
        mmcrExtra$renderGate(gui,x,y,width,12,RecipeText.SCALE,EnvironmentRecipeLine.HEIGHT);
        ci.cancel();
    }

    @Inject(method="draw",at=@At("HEAD"),cancellable=true)
    private void mmcrExtra$fixedLine(GuiGraphics gui,int x,int y,int width,CallbackInfo ci) {
        if (!(condition instanceof PortalCondition)) return;
        int height = Minecraft.getInstance().font.lineHeight;
        mmcrExtra$renderGate(gui,x,y,width,height,1f,height);
        ci.cancel();
    }

    @Unique private void mmcrExtra$renderGate(GuiGraphics gui,int x,int y,int width,int icon,float scale,int height) {
        var font = Minecraft.getInstance().font;
        gui.pose().pushPose();
        try {
            gui.pose().translate(x,y+(height-icon)/2f,0);
            gui.pose().scale(icon/16f,icon/16f,1);
            gui.renderItem(BotaniaBlocks.alfPortal.asItem().getDefaultInstance(),0,0);
        } finally {
            gui.pose().popPose();
        }
        gui.pose().pushPose();
        try {
            gui.pose().translate(x+icon+2,y+(height-font.lineHeight*scale)/2f,0);
            gui.pose().scale(scale,scale,1);
            var text = font.substrByWidth(label,Math.max(0,(int)((width-icon-2)/scale)));
            gui.drawString(font, Language.getInstance().getVisualOrder(text),0,0,0xff404040,false);
        } finally {
            gui.pose().popPose();
        }
    }
}
