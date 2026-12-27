package dev.mmcrextra.integration.anvil;

import cn.howxu.mmcr.api.capability.CapabilityType;
import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.async.AsyncCapabilitySnapshot;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import cn.howxu.mmcr.api.capability.status.FailureReason;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import cn.howxu.mmcr.internal.recipe.CompatSearchValues;
import cn.howxu.mmcr.internal.recipe.ConditionCapture;
import cn.howxu.mmcr.internal.recipe.RecipeSearchSnapshot;
import cn.howxu.mmcr.util.IOType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.CorePortCapability;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** Power is capacity held by the running lane, not a material or an FE debit. */
public record GridRequirement(int kw, List<String> tags) implements ConditionCapture, dev.mmcrextra.integration.SensorPlan.Admission {
    public static final ResourceLocation ID = MMCRExtra.extraId("anvil_grid");
    private static final Codec<Integer> POWER = Codec.of(Codec.INT, Codec.DOUBLE.flatMap(n ->
            n >= 1 && n <= Integer.MAX_VALUE && n == Math.rint(n) ? DataResult.success(n.intValue())
                    : DataResult.error(() -> "kw must be an integer in [1, 2147483647]")));
    public static final MapCodec<GridRequirement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("type").forGetter(r -> ID.toString()),
            POWER.fieldOf("kw").forGetter(GridRequirement::kw),
            MachineRequirement.TAGS_CODEC.optionalFieldOf("tags", List.of()).forGetter(GridRequirement::tags)
    ).apply(i, (type, power, tags) -> new GridRequirement(power, tags)));
    public static final RequirementType<GridRequirement> TYPE = new RequirementType.Definition<>(ID, CODEC, new Handler());

    public GridRequirement {
        if (kw <= 0) throw new IllegalArgumentException("Demand must be positive (kW)");
        tags = List.copyOf(tags);
    }

    public static void register() { RequirementHandlerRegistry.register(TYPE); }
    @Override public RequirementType<GridRequirement> type() { return TYPE; }
    @Override public RecipeModifier.IOType io() { return RecipeModifier.IOType.INPUT; }
    @Override public FailureReason shortageReason() { return BuiltinFailureReasons.MISSING_ENERGY; }
    @Override public long batchAmount(int duration) { return 0; }
    @Override public float consumptionProbability() { return 1f; }
    @Override public boolean displaysIngredientSlot() { return false; }
    @Override public boolean participatesInSearch() { return true; }
    @Override public boolean searchAvailable() { return true; }
    @Override public Object derivationVersion() { return TYPE.handler(); }

    private static GridNode node(MachineCapability capability) {
        if (capability instanceof GridNode.Host host) return host.gridNode();
        return capability instanceof CorePortCapability c && c.port instanceof GridNode.Host host
                ? host.gridNode() : null;
    }

    @Override public boolean supportsPort(MachineCapability capability, AsyncCapabilitySnapshot snapshot) {
        return node(capability) != null;
    }

    @Override public RecipeSearchSnapshot.Rule captureRule(int index, boolean partial, List<Integer> matching, Ports ports) {
        // Capture numbers and opaque local IDs only. A worker must never touch a live level or grid.
        var free = new LinkedHashMap<Integer, Integer>();
        for (int i : matching) {
            var tap = node(ports.get(i));
            Object id = tap == null ? null : tap.network();
            if (id != null) free.putIfAbsent(ports.identity(id), Math.max(0, tap.remaining()));
        }
        return new RecipeSearchSnapshot.Rule(index, ID, RecipeSearchSnapshot.Kind.CONDITION,
                IOType.INPUT, 0L, 0.0, 1f, 1f, false, true, Set.of(), null, List.of(),
                shortageReason().id(), new Search(kw, Collections.unmodifiableMap(free)));
    }

    private static final class SearchBudget {
        final Map<Integer, Integer> used = new HashMap<>();
    }

    record Search(int kw, Map<Integer, Integer> free) implements CompatSearchValues.Condition {
        @Override public ResourceLocation reserve(RecipeSearchSnapshot.Rule rule, long parallel,
                long requested, long consumed, CompatSearchValues.Budget budget) {
            var used = budget.get(SearchBudget.class, SearchBudget::new).used;
            int best = -1, room = 0;
            for (var e : free.entrySet()) {
                int left = e.getValue() - used.getOrDefault(e.getKey(), 0);
                if (left > room) {
                    room = left;
                    best = e.getKey();
                }
            }
            if (parallel <= 0 || parallel > room / kw) return BuiltinFailureReasons.MISSING_ENERGY.id();
            used.merge(best, (int) (parallel * kw), Math::addExact);
            return null;
        }
    }

    public static final class Handler implements RequirementHandler<GridRequirement> {
        @Override public RequirementExecutionPolicy execution(GridRequirement value) {
            // Initially committed with the start plan. Recheck the same holding every processing
            // tick, including the first tick after a structure or world reload.
            return RequirementExecutionPolicy.TICK_IO;
        }

        @Override public List<ResourceWakeup> resourceWakeups(GridRequirement r) {
            var family = new CapabilityType(ID);
            return List.of(new ResourceWakeup(Set.of(BuiltinFailureReasons.MISSING_ENERGY.id()),
                    WakeupReason.INPUT_AVAILABLE, key -> ID.equals(key) || family.equals(key)));
        }

        @Override public RequirementPlan plan(GridRequirement r, List<MachineCapability> ports, PlanningContext ctx) {
            var nodes = ports.stream().map(GridRequirement::node).filter(Objects::nonNull).distinct().toList();
            var lane = ctx.reservationOwner() instanceof LaneReservations owner ? owner : null;
            var session = lane == null ? null : lane.holding(GridSession.class, GridSession::new);
            int index = ctx.requirementIndex();
            var best = GridSession.choose(nodes, session, index, ctx.reservations());
            if (best == null || best.room() < r.kw)
                return RequirementHandlerSupport.blockedPlan(r, ctx, r.shortageReason());
            long limit = Math.min(ctx.requestedParallelism(), best.room() / r.kw);
            RequirementPlan.OperationFactory factory = (count, branch) -> {
                var choice = GridSession.choose(nodes, session, index, branch);
                if (choice == null || count < 1 || count > choice.room() / r.kw)
                    return failed(r, ctx);
                int demand = (int) (count * r.kw);
                if (!choice.reserve(demand, branch)) return failed(r, ctx);
                CapabilityOperation commit = () -> session != null && session.apply(index, choice, demand)
                        ? CapabilityResult.successful()
                        : CapabilityResult.failure(RequirementHandlerSupport.blocked(r, ctx, r.shortageReason()));
                return new RequirementPlan.OperationPlan(List.of(lane == null ? commit : lane.owned(commit)), null);
            };
            return RequirementHandlerSupport.deferredPlan(ctx, limit, factory, RequirementHandlerSupport.reservationFactory(factory));
        }

        private static RequirementPlan.OperationPlan failed(GridRequirement r, PlanningContext ctx) {
            return new RequirementPlan.OperationPlan(List.of(), RequirementHandlerSupport.blocked(r, ctx, r.shortageReason()));
        }
    }
}
