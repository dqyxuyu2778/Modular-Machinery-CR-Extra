package dev.mmcrextra.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.mmcrextra.integration.client.jei.AuraJei;
import java.util.List;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "cn.howxu.mmcr.compat.jei.recipe.layout.FixedRecipePage", remap = false)
public abstract class AuraFixedTooltipMixin {
    @ModifyExpressionValue(method = "getTooltip", at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/compat/jei/recipe/RecipeText;tooltip()Ljava/util/List;"))
    private List<Component> extra$auraCell(List<Component> original, ITooltipBuilder tooltip, double x, double y) {
        return AuraJei.at(original, x - 8);
    }
}
