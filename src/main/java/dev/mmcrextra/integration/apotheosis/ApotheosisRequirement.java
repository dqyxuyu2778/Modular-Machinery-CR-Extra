package dev.mmcrextra.integration.apotheosis;

import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.capability.plan.RequirementPlan;
import cn.howxu.mmcr.api.capability.status.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.api.enchant.*;
import dev.mmcrextra.integration.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Non-consuming sensor. One map is a conjunction on one physical port, not a sum over ports. */
public record ApotheosisRequirement(@Nullable ApotheosisStat stat, double minimum, double maximum,
        List<String> tags, StatRequirements requirements) implements MachineRequirement, SensorPlan.Admission {
    private static final String ID = "mmcr_extra:apotheosis";
    private static final Codec<Double> BOUND = Codec.DOUBLE.validate(n -> Double.isFinite(n) && n >= 0 && n <= 100
            && java.math.BigDecimal.valueOf(n).stripTrailingZeros().scale() <= 1 ? DataResult.success(n)
            : DataResult.error(() -> "Apotheosis bounds must be 0..100 with at most one decimal place"));

    /** Reject ambiguous requests instead of silently dropping either set of bounds. */
    private record Wire(String type, Optional<ApotheosisStat> stat, Optional<Double> min, Optional<Double> max,
                        List<String> tags, Optional<StatRequirements> ranges) {
        DataResult<ApotheosisRequirement> decode() {
            if (ranges.isPresent()) {
                if (stat.isPresent() || min.isPresent() || max.isPresent() || ranges.get().isEmpty())
                    return DataResult.error(() -> "Use non-empty requirements OR stat/min/max, never both");
                return DataResult.success(new ApotheosisRequirement(ranges.get(), tags));
            }
            if (stat.isEmpty()) return DataResult.error(() -> "Missing stat or requirements in " + ID);
            if (min.orElse(0D) > max.orElse(100D)) return DataResult.error(() -> "Minimum exceeds maximum");
            return DataResult.success(new ApotheosisRequirement(stat.get(), min.orElse(0D), max.orElse(100D), tags));
        }

        static DataResult<Wire> encode(ApotheosisRequirement r) {
            return DataResult.success(new Wire(ID, Optional.ofNullable(r.stat),
                    r.minimum == 0D ? Optional.empty() : Optional.of(r.minimum),
                    r.maximum == 100D ? Optional.empty() : Optional.of(r.maximum), r.tags,
                    r.stat == null ? Optional.of(r.requirements) : Optional.empty()));
        }
    }

    public static final MapCodec<ApotheosisRequirement> CODEC = RecordCodecBuilder.<Wire>mapCodec(i -> i.group(
            Codec.STRING.fieldOf("type").forGetter(Wire::type),
            ApotheosisStat.CODEC.optionalFieldOf("stat").forGetter(Wire::stat),
            BOUND.optionalFieldOf("min").forGetter(Wire::min),
            BOUND.optionalFieldOf("max").forGetter(Wire::max),
            Codec.STRING.listOf().optionalFieldOf("tags", List.of()).forGetter(Wire::tags),
            StatRequirements.CODEC.optionalFieldOf("requirements").forGetter(Wire::ranges)
    ).apply(i, Wire::new)).flatXmap(Wire::decode, Wire::encode);
    public static final RequirementType<ApotheosisRequirement> TYPE =
            new RequirementType.Definition<>(MMCRExtra.id("apotheosis"), CODEC, new Handler());

    public ApotheosisRequirement {
        tags = List.copyOf(tags);
        Objects.requireNonNull(requirements);
        if (requirements.isEmpty()) throw new IllegalArgumentException("Missing Apotheosis requirements");
        if (!Double.isFinite(minimum) || !Double.isFinite(maximum)
                || minimum < 0 || maximum > 100 || minimum > maximum)
            throw new IllegalArgumentException("Invalid Apotheosis range");
        if (stat == null ? minimum != 0 || maximum != 100 : requirements.ranges().size() != 1
                || !new StatRange(minimum, maximum).equals(requirements.ranges().get(stat.key())))
            throw new IllegalArgumentException("Conflicting Apotheosis bounds");
    }

    // Preserve the original constructor, accessors, one-decimal bounds, tags and wire format.
    public ApotheosisRequirement(ApotheosisStat stat, double min, double max, List<String> tags) {
        this(stat, min, max, tags, new StatRequirements(Map.of(stat.key(), new StatRange(min, max))));
    }

    public ApotheosisRequirement(StatRequirements requirements, List<String> tags) {
        this(null, 0, 100, tags, requirements);
    }

    public RequirementType<ApotheosisRequirement> type() { return TYPE; }
    public RecipeModifier.IOType io() { return RecipeModifier.IOType.INPUT; }
    public boolean matches(ApotheosisStats.Reading r) {
        return stat != null && r.valid() && r.value(stat) >= minimum && r.value(stat) <= maximum;
    }

    public static void register() {
        for (Problem p : Problem.values()) FailureReasonRegistry.register(p.reason);
        RequirementHandlerRegistry.register(TYPE);
    }

    private enum Problem {
        MISSING, INVALID, UNSUPPORTED, LOW, HIGH;
        final FailureReason reason;
        Problem() {
            var key = name().toLowerCase(Locale.ROOT);
            reason = new FailureReason(MMCRExtra.id("enchant_" + key), "failure.mmcr_extra.enchant." + key,
                    BuiltinFailureReasons.MISSING_INPUT.priority());
        }
    }

    public static final class Handler extends SensorPlan.Observation<ApotheosisRequirement, ApotheosisStats.Probe> {
        private static final List<ResourceWakeup> WAKEUPS = List.of(new ResourceWakeup(
                Set.of(Problem.MISSING.reason.id(), Problem.INVALID.reason.id(), Problem.UNSUPPORTED.reason.id(),
                        Problem.LOW.reason.id(), Problem.HIGH.reason.id(), BuiltinFailureReasons.MISSING_INPUT.id()),
                WakeupReason.INPUT_AVAILABLE, key -> CorePortKind.APOTHEOSIS_SENSOR.familyId().equals(key)
                        || CorePortKind.APOTHEOSIS_SENSOR.capabilityType().equals(key)));

        @Override public List<ResourceWakeup> resourceWakeups(ApotheosisRequirement r) { return WAKEUPS; }

        // Preserve the existing typed JVM descriptor for compiled integrations.
        @Override public RequirementPlan plan(ApotheosisRequirement condition, List<MachineCapability> capabilities, PlanningContext context) {
            return super.plan(condition, capabilities, context);
        }

        @Override protected ApotheosisStats.Probe sensor(MachineCapability capability) {
            return capability instanceof CorePortCapability c ? c.enchanting : null;
        }

        @Override protected boolean matches(ApotheosisRequirement condition, ApotheosisStats.Probe port) {
            return condition.requirements.matches(port.sample());
        }

        @Override protected boolean matchesLive(ApotheosisRequirement condition, ApotheosisStats.Probe port,
                                                 @Nullable PlanningContext pass) {
            return condition.requirements.matches(port.recheck(pass));
        }

        @Override protected Map<String, String> failureDetails(ApotheosisRequirement condition) {
            return condition.stat == null ? Map.of()
                    : Map.of("stat", condition.stat.getSerializedName(), "min", ApotheosisStat.format(condition.minimum),
                    "max", ApotheosisStat.format(condition.maximum));
        }

        @Override protected ExecutionStatus blocked(ApotheosisRequirement r, List<ApotheosisStats.Probe> ports,
                                                    PlanningContext context) {
            // Prefer a supported but out-of-range value over another sensor's unsupported result.
            var problem = ports.isEmpty() ? Problem.MISSING : Problem.INVALID;
            ResourceLocation failed = null;
            Double value = null;
            search: for (var sensor : ports) {
                var frame = sensor.published();
                if (!frame.valid()) continue;
                for (var entry : r.requirements.ranges().entrySet()) {
                    var key = entry.getKey();
                    if (!frame.supports(key)) {
                        if (failed == null) {
                            problem = Problem.UNSUPPORTED;
                            failed = key;
                        }
                    } else if (!entry.getValue().matches(frame.value(key))) {
                        failed = key;
                        value = frame.value(key);
                        var min = entry.getValue().min();
                        problem = min != null && value < min ? Problem.LOW : Problem.HIGH;
                        break search;
                    }
                }
            }
            if (failed == null) return RequirementHandlerSupport.blocked(r, context, problem.reason, failureDetails(r));
            var details = new HashMap<>(failureDetails(r));
            var range = r.requirements.ranges().get(failed);
            details.put("attribute", failed.toString());
            if (value != null) details.put("value", value.toString());
            if (range.min() != null) details.put("min", range.min().toString());
            if (range.max() != null) details.put("max", range.max().toString());
            return RequirementHandlerSupport.blocked(r, context, problem.reason, details);
        }
    }
}
