package dev.mmcrextra.integration.client.jei;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.math.BigDecimal;
import net.minecraft.network.chat.Component;

/** Exact inclusive radiation bounds, not a consumable radiation amount. */
public record RadiationConditionIngredient(double minimum, double maximum) implements ExtraJeiIngredient {
    public static final Codec<RadiationConditionIngredient> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("minimum").forGetter(RadiationConditionIngredient::minimum),
            Codec.DOUBLE.fieldOf("maximum").forGetter(RadiationConditionIngredient::maximum)
    ).apply(i, RadiationConditionIngredient::new));
    public RadiationConditionIngredient {
        if (!Double.isFinite(minimum) || !Double.isFinite(maximum) || minimum < 0 || maximum < minimum)
            throw new IllegalArgumentException("Invalid radiation condition interval");
    }
    public Component description() {
        if (maximum == Double.MAX_VALUE) return Component.translatable("jei.mmcr_extra.condition.radiation_min", number(minimum));
        if (minimum == 0) return Component.translatable("jei.mmcr_extra.condition.radiation_max", number(maximum));
        return Component.translatable("jei.mmcr_extra.condition.radiation_range", number(minimum), number(maximum));
    }
    private static String number(double n) { return BigDecimal.valueOf(n).stripTrailingZeros().toPlainString(); }
 public void addTo(mezz.jei.api.gui.builder.IRecipeSlotBuilder slot){slot.addIngredient(MmcrConditionJeiPlugin.RADIATION,this);}
}
