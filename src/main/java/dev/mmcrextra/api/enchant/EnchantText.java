package dev.mmcrextra.api.enchant;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/** Client callers use the synchronized view. Server-created components use the explicit-data overload. */
public final class EnchantText {
    private static final String PREFIX = "mmcr_extra.enchant.";
    private EnchantText() {}

    public static List<ResourceLocation> ordered(Collection<ResourceLocation> ids) {
        return ordered(IndustrialEnchanting.client(), ids);
    }
    public static List<ResourceLocation> ordered(EnchantData data, Collection<ResourceLocation> ids) {
        return ids.stream().sorted(Comparator.<ResourceLocation>comparingInt(id -> {
            var stat = data.definition(id);
            return stat == null ? Integer.MAX_VALUE : stat.order();
        }).thenComparing(Comparator.naturalOrder())).toList();
    }

    public static MutableComponent name(ResourceLocation id) { return name(IndustrialEnchanting.client(),id); }
    public static MutableComponent name(EnchantData data, ResourceLocation id) {
        var stat = data.definition(id);
        return stat == null ? Component.literal(id.toString()).withColor(0xef685c)
                : Component.translatableWithFallback(stat.translationKey(), id.toString()).withColor(stat.color());
    }

    public static MutableComponent value(ResourceLocation id, double n) { return value(IndustrialEnchanting.client(),id,n); }
    public static MutableComponent value(EnchantData data, ResourceLocation id, double n) {
        var stat = data.definition(id);
        if (stat == null) return Component.literal(BigDecimal.valueOf(n).stripTrailingZeros().toPlainString());
        return Component.literal(BigDecimal.valueOf(n).setScale(stat.precision(), RoundingMode.HALF_UP)
                .toPlainString() + stat.unit()).withColor(stat.color());
    }

    /** A displayed inclusive endpoint must not round into a different valid recipe interval. */
    public static MutableComponent bound(ResourceLocation id, double n) { return bound(IndustrialEnchanting.client(), id, n); }
    public static MutableComponent bound(EnchantData data, ResourceLocation id, double n) {
        var def = data.definition(id);
        if (def == null) return value(data, id, n);
        var number = BigDecimal.valueOf(n).stripTrailingZeros();
        var text = number.scale() > 16 ? number.toString()
                : number.setScale(Math.max(def.precision(), number.scale())).toPlainString();
        return Component.literal(text + def.unit()).withColor(def.color());
    }

    /** Keep both exact endpoints in narrow panels. Identical units need only one suffix. */
    public static String compactBounds(EnchantData data, ResourceLocation id, StatRange r) {
        if (r.min() == null) return "≤" + bound(data, id, r.max()).getString();
        if (r.max() == null) return "≥" + bound(data, id, r.min()).getString();
        if (r.min().doubleValue() == r.max().doubleValue())
            return "=" + bound(data, id, r.min()).getString();
        String lower = bound(data, id, r.min()).getString();
        var stat = data.definition(id);
        if (stat != null) lower = lower.substring(0, lower.length() - stat.unit().length());
        return lower + "~" + bound(data, id, r.max()).getString();
    }

    /** Only the light backgrounds of machine panels and fixed JEI pages use this
     * variant. Keep translated contents intact when the server constructs a menu. */
    public static MutableComponent onPanel(Component line) {
        var tint = line.getStyle().getColor();
        int rgb = tint == null ? 0x383139 : (tint.getValue() & 0xFEFEFE) >>> 1;
        var text = line.plainCopy().withColor(rgb);
        for (var part : line.getSiblings()) text.append(part.copy().withColor(0x302934));
        return text;
    }

    public static MutableComponent current(ResourceLocation id, double n) { return current(IndustrialEnchanting.client(),id,n); }
    public static MutableComponent current(EnchantData data, ResourceLocation id, double n) {
        return name(data,id).append(" ").append(value(data,id,n));
    }

    public static MutableComponent required(ResourceLocation id, StatRange r) {
        return required(IndustrialEnchanting.client(), id, r);
    }
    public static MutableComponent required(EnchantData data, ResourceLocation id, StatRange r) {
        var text = name(data,id);
        if (r.min() == null) return text.append(" ≤ ").append(bound(data,id,r.max()));
        if (r.max() == null) return text.append(" ≥ ").append(bound(data,id,r.min()));
        if (r.min().doubleValue() == r.max().doubleValue()) return text.append(" = ").append(bound(data,id,r.min()));
        return text.append(" ").append(bound(data,id,r.min())).append(" ~ ").append(bound(data,id,r.max()));
    }

    public static MutableComponent status(ResourceLocation id, StatRange r, StatSnapshot snapshot) {
        return status(IndustrialEnchanting.client(), id, r, snapshot);
    }
    public static MutableComponent status(EnchantData data, ResourceLocation id, StatRange r, StatSnapshot snapshot) {
        var label = required(data,id,r);
        if (!snapshot.supports(id))
            return label.append(" ").append(Component.translatable(PREFIX + "unsupported").withColor(0xeb685b));
        double v = snapshot.value(id);
        boolean ok = r.matches(v);
        var key = ok ? "satisfied" : r.min() != null && v < r.min() ? "below" : "above";
        return label.append("  ").append(Component.translatable(PREFIX + key, value(data,id,v))
                .withColor(ok ? 0x72c990 : 0xf47d60));
    }
}
