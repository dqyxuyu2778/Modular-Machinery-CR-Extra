package dev.mmcrextra.api.enchant;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Immutable policy for one receiver instance. Never store a world or a block entity here. */
public record ReceiverPolicy(Mode mode, Set<ResourceLocation> attributes,
                             BlockSelector sources, Map<ResourceLocation, Rule> rules) {
    public enum Mode { ALL, WHITELIST, BLACKLIST, NONE }
    public static final ReceiverPolicy ALL = of(Mode.ALL, Set.of());
    public static final ReceiverPolicy NONE = of(Mode.NONE, Set.of());
    private static final ReceiverPolicy NATIVE = of(Mode.WHITELIST, IndustrialEnchanting.NATIVE.keySet());

    public ReceiverPolicy {
        Objects.requireNonNull(mode);
        Objects.requireNonNull(sources);
        attributes = Set.copyOf(attributes);
        rules = Map.copyOf(rules);
    }

    public static ReceiverPolicy of(Mode mode, Set<ResourceLocation> ids) {
        return new ReceiverPolicy(mode, ids, BlockSelector.ANY, Map.of());
    }

    public ReceiverPolicy withFilter(Mode mode, Set<ResourceLocation> ids) {
        return new ReceiverPolicy(mode, ids, sources, rules);
    }

    public ReceiverPolicy withRule(ResourceLocation id, Rule rule) {
        var changed = new LinkedHashMap<>(rules);
        changed.put(id, rule);
        return new ReceiverPolicy(mode, attributes, sources, changed);
    }

    public boolean allows(ResourceLocation id) {
        return switch (mode) {
            case ALL -> true;
            case NONE -> false;
            case WHITELIST -> attributes.contains(id);
            case BLACKLIST -> !attributes.contains(id);
        };
    }

    /** Intersect with the native trio. A denied stat stays unsupported, including at zero. */
    ReceiverPolicy nativeOnly() {
        if (this == ALL) return NATIVE;
        if (mode == Mode.NONE || mode == Mode.WHITELIST && IndustrialEnchanting.NATIVE.keySet().containsAll(attributes))
            return this;
        var allowed = new java.util.HashSet<>(IndustrialEnchanting.NATIVE.keySet());
        allowed.removeIf(id -> !allows(id));
        return withFilter(Mode.WHITELIST, allowed);
    }

    boolean permitsCustom() {
        return mode != Mode.NONE && (mode != Mode.WHITELIST || !IndustrialEnchanting.NATIVE.keySet().containsAll(attributes));
    }

    public Rule rule(ResourceLocation id) { return rules.getOrDefault(id, Rule.DEFAULT); }

    public record Rule(double multiplier, @Nullable Double min, @Nullable Double max,
                       boolean allowNegative, boolean allowDynamic, BlockSelector sources) {
        public static final Rule DEFAULT = new Rule(1, null, null, true, true, BlockSelector.ANY);

        public Rule {
            Objects.requireNonNull(sources);
            if (!Double.isFinite(multiplier) || multiplier < 0
                    || min != null && !Double.isFinite(min) || max != null && !Double.isFinite(max)
                    || min != null && max != null && min > max || !allowNegative && max != null && max < 0)
                throw new IllegalArgumentException("Invalid receiver multiplier or interval");
        }

        double lower(StatDefinition stat) {
            return Math.max(allowNegative ? stat.min() : Math.max(0, stat.min()), min == null ? stat.min() : min);
        }

        double upper(StatDefinition stat) {
            return max == null ? stat.max() : Math.min(stat.max(), max);
        }

        void verify(StatDefinition stat) {
            if (lower(stat) > upper(stat)) throw new IllegalArgumentException("Receiver interval outside definition");
        }

        double clamp(StatDefinition stat, double value) {
            return Math.clamp(value, lower(stat), upper(stat));
        }
    }
}
