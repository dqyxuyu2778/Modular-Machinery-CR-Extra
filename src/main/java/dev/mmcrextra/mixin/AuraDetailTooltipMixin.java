package dev.mmcrextra.mixin;

import cn.howxu.mmcr.compat.jei.MachineRecipeCategory;
import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import cn.howxu.mmcr.compat.jei.MachineRecipeLayout;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.mmcrextra.integration.client.jei.AuraJei;
import java.util.List;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MachineRecipeCategory.class, remap = false)
public abstract class AuraDetailTooltipMixin {
    @ModifyExpressionValue(method = "metadataTooltip", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcn/howxu/mmcr/compat/jei/RecipeDetails$Row;tooltip()Ljava/util/List;"))
    private List<Component> extra$auraCell(List<Component> original, ITooltipBuilder tooltip,
            MachineRecipeDisplay recipe, MachineRecipeLayout layout, double x, double y) {
        return AuraJei.at(original, x - layout.durationTextX());
    }
}
