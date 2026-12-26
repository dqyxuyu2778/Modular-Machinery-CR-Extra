package dev.mmcrextra.integration.spiritus;

import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.*;
import java.util.*;

/** Chunk Spiritus is a start-paid ambient input, independent of AE keys and port buffers. */
public record SpiritusRequirement(SpiritusType spiritus, double amount, List<String> tags) implements MachineRequirement {
    public static final MapCodec<SpiritusRequirement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.fieldOf("type").forGetter(r -> "mmcr_extra:spiritus"),
        SpiritusType.CODEC.fieldOf("spiritus").forGetter(SpiritusRequirement::spiritus),
        Codec.DOUBLE.validate(n -> Double.isFinite(n) && n > 0 ? DataResult.success(n) : DataResult.error(() -> "Spiritus amount must be finite and positive")).fieldOf("amount").forGetter(SpiritusRequirement::amount),
        Codec.STRING.listOf().optionalFieldOf("tags", List.of()).forGetter(SpiritusRequirement::tags)
    ).apply(i, (ignored, type, amount, tags) -> new SpiritusRequirement(type, amount, tags)));
    public static final RequirementType<SpiritusRequirement> TYPE = new RequirementType.Definition<>(MMCRExtra.id("spiritus"), CODEC, new Handler());
    public SpiritusRequirement {
        Objects.requireNonNull(spiritus);
        if (!Double.isFinite(amount) || amount <= 0) throw new IllegalArgumentException("Invalid Spiritus amount");
        tags = List.copyOf(tags);
    }
    @Override public RequirementType<SpiritusRequirement> type() { return TYPE; }
    @Override public RecipeModifier.IOType io() { return RecipeModifier.IOType.INPUT; }
    public static void register() { RequirementHandlerRegistry.register(TYPE); }
    private static ExecutionStatus blocked(SpiritusRequirement r, PlanningContext c) {
        return RequirementHandlerSupport.blocked(r, c, BuiltinFailureReasons.MISSING_INPUT, Map.of("spiritus", r.spiritus.getSerializedName(), "amount", SpiritusAccess.format(r.amount)));
    }
    public static final class Handler implements RequirementHandler<SpiritusRequirement> {
        @Override public RequirementPlan plan(SpiritusRequirement r, List<MachineCapability> caps, PlanningContext c) {
            var seen = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
            var ports = caps.stream().filter(CorePortCapability.class::isInstance).map(CorePortCapability.class::cast)
                .map(cap -> cap.port).filter(p -> p.portKind == CorePortKind.SPIRITUS_INPUT && p.getLevel() != null)
                .filter(p -> seen.add(SpiritusAccess.identity(p, r.spiritus))).toList();
            double total = ports.stream().mapToDouble(p -> available(p, r.spiritus, c.reservations())).sum();
            long maximum = Math.min(c.requestedParallelism(), (long)Math.floor(total / r.amount));
            if (maximum <= 0) return new RequirementPlan(c.requirementIndex(), 0, List.of(), blocked(r,c));
            return RequirementHandlerSupport.deferredPlan(c, maximum,
                (n,res) -> allocate(r, ports, c, n, res, true),
                RequirementHandlerSupport.reservationFactory((n,res) -> allocate(r, ports, c, n, res, false)));
        }
        private static double available(CorePortEntity p, SpiritusType type, PlanningReservations res) {
            // MMCR's native double reservation accumulator preserves fractional units and copy() semantics.
            // Dedicated chunk/type tokens cannot overlap with Create stress identities.
            return Math.max(0, SpiritusAccess.amount(p,type) - res.reservedStress(SpiritusAccess.identity(p,type)));
        }
        private static RequirementPlan.OperationPlan allocate(SpiritusRequirement r, List<CorePortEntity> ports,
                PlanningContext c, long parallel, PlanningReservations res, boolean operations) {
            double remaining = r.amount * parallel;
            if (!Double.isFinite(remaining)) return new RequirementPlan.OperationPlan(List.of(), blocked(r,c));
            var allocations = new LinkedHashMap<CorePortEntity, Double>();
            for (var p : ports) {
                double n = Math.min(remaining, available(p,r.spiritus,res));
                if (n <= 0) continue;
                if (!res.reserveStress(SpiritusAccess.identity(p,r.spiritus), n, SpiritusAccess.amount(p,r.spiritus)))
                    return new RequirementPlan.OperationPlan(List.of(), blocked(r,c));
                allocations.put(p,n); remaining -= n;
                if (remaining == 0) break;
            }
            if (remaining > 0) return new RequirementPlan.OperationPlan(List.of(), blocked(r,c));
            if (!operations) return new RequirementPlan.OperationPlan(List.of(), null);
            var operation = new NativeCapabilityOperation() {
                private boolean committed;
                public CapabilityResult commit() {
                    if (committed) return CapabilityResult.successful();
                    // Validate every distinct chunk before taking any resource. Commits run on the server thread.
                    for (var a : allocations.entrySet()) if (SpiritusAccess.amount(a.getKey(),r.spiritus) < a.getValue())
                        return CapabilityResult.failure(blocked(r,c));
                    for (var a : allocations.entrySet()) if (SpiritusAccess.drain(a.getKey(),r.spiritus,a.getValue()) < a.getValue())
                        return CapabilityResult.failure(blocked(r,c));
                    committed = true; return CapabilityResult.successful();
                }
            };
            return new RequirementPlan.OperationPlan(List.of(operation), null);
        }
    }

    @Override public cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy execution() {
        return cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy.START_MATERIAL;
    }
    @Override public float consumptionProbability() { return 1F; }
}
