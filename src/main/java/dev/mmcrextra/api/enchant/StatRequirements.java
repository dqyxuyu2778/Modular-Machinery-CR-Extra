package dev.mmcrextra.api.enchant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public record StatRequirements(Map<ResourceLocation, StatRange> ranges) {
    public static final StatRequirements EMPTY = new StatRequirements(Map.of());
    private static final Codec<ResourceLocation> ID = Codec.STRING.comapFlatMap(s -> {
        var id = ResourceLocation.tryParse(s);
        return id != null && !id.getPath().isEmpty() && id.toString().equals(s)
                ? DataResult.success(id) : DataResult.error(() -> "Expected namespace:attribute, got " + s);
    }, ResourceLocation::toString);
    public static final Codec<StatRequirements> CODEC = Codec.unboundedMap(ID, StatRange.CODEC)
            .xmap(StatRequirements::new, StatRequirements::ranges);

    public StatRequirements {
        ranges = ranges.isEmpty() ? Map.of() : Collections.unmodifiableMap(new TreeMap<>(Map.copyOf(ranges)));
    }

    public boolean isEmpty() { return ranges.isEmpty(); }

    public boolean matches(StatSnapshot reading) {
        if (isEmpty()) return true;
        for (var entry : ranges.entrySet()) {
            if (!reading.supports(entry.getKey()) || !entry.getValue().matches(reading.value(entry.getKey())))
                return false;
        }
        return true;
    }

    @Nullable public Component failure(StatSnapshot reading) {
        for (var e : ranges.entrySet())
            if (!reading.supports(e.getKey()) || !e.getValue().matches(reading.value(e.getKey())))
                return EnchantText.status(IndustrialEnchanting.server(), e.getKey(), e.getValue(), reading);
        return null;
    }
}
