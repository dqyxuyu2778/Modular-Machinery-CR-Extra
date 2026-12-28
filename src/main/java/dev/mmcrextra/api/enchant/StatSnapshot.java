package dev.mmcrextra.api.enchant;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** One immutable reading, safe on planning workers. Absence means unsupported, not zero. */
public record StatSnapshot(boolean valid, Map<ResourceLocation, Double> values) {
    public static final StatSnapshot EMPTY = new StatSnapshot(false, Map.of());

    public StatSnapshot {
        values = valid ? Map.copyOf(values) : Map.of();
        for (double value : values.values())
            if (!Double.isFinite(value)) throw new IllegalArgumentException("Non-finite industrial reading");
    }

    public boolean supports(ResourceLocation id) { return valid && values.containsKey(id); }

    public double value(ResourceLocation id) {
        Double value = values.get(id);
        if (value == null) throw new IllegalArgumentException("Unsupported industrial attribute: " + id);
        return value;
    }

    // Display/transport only. Never use a persisted client reading to authorise payment.
    public CompoundTag save() {
        CompoundTag out = new CompoundTag();
        if (valid) {
            CompoundTag data = new CompoundTag();
            values.forEach((id, v) -> data.putDouble(id.toString(), v));
            out.put("values", data);
        }
        return out;
    }

    public static StatSnapshot load(CompoundTag input) {
        if (!input.contains("values", Tag.TAG_COMPOUND)) return EMPTY;
        var values = new LinkedHashMap<ResourceLocation, Double>();
        var data = input.getCompound("values");
        for (String key : data.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id == null || !id.toString().equals(key) || !data.contains(key, Tag.TAG_DOUBLE)) return EMPTY;
            double v = data.getDouble(key);
            if (!Double.isFinite(v)) return EMPTY;
            values.put(id, v);
        }
        return new StatSnapshot(true, values);
    }
}
