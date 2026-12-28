package dev.mmcrextra.api.enchant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/** Inclusive, in machine units. No clamping the observed value to make it match. */
public record StatRange(@Nullable Double min, @Nullable Double max) {
    private record Fields(Optional<Double> min, Optional<Double> max, Optional<Double> exact) {}
    private static final Codec<Double> BOUND = Codec.DOUBLE.validate(d -> Double.isFinite(d)
            ? DataResult.success(d) : DataResult.error(() -> "Expected a finite stat bound"));
    public static final Codec<StatRange> CODEC = RecordCodecBuilder.<Fields>create(i -> i.group(
            BOUND.optionalFieldOf("min").forGetter(Fields::min),
            BOUND.optionalFieldOf("max").forGetter(Fields::max),
            BOUND.optionalFieldOf("exact").forGetter(Fields::exact)
    ).apply(i, Fields::new)).comapFlatMap(f -> {
        if (f.exact.isPresent()) {
            if (f.min.isPresent() || f.max.isPresent())
                return DataResult.error(() -> "Use either exact or min/max, not both");
            return DataResult.success(new StatRange(f.exact.get(), f.exact.get()));
        }
        if (f.min.isEmpty() && f.max.isEmpty()) return DataResult.error(() -> "Missing stat bounds");
        if (f.min.isPresent() && f.max.isPresent() && f.min.get() > f.max.get())
            return DataResult.error(() -> "Stat minimum exceeds maximum");
        return DataResult.success(new StatRange(f.min.orElse(null), f.max.orElse(null)));
    }, r -> new Fields(Optional.ofNullable(r.min), Optional.ofNullable(r.max), Optional.empty()));

    public StatRange {
        if (min == null && max == null || min != null && !Double.isFinite(min)
                || max != null && !Double.isFinite(max) || min != null && max != null && min > max)
            throw new IllegalArgumentException("Invalid industrial stat interval");
    }

    public boolean matches(double value) {
        return Double.isFinite(value) && (min == null || value >= min) && (max == null || value <= max);
    }
}
