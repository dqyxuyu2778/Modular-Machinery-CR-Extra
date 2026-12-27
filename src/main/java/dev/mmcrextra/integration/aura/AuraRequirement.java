package dev.mmcrextra.integration.aura;

import cn.howxu.mmcr.api.capability.CapabilityType;
import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.async.AsyncCapabilitySnapshot;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import cn.howxu.mmcr.api.capability.status.ExecutionStatus;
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

/** Ambient start material. Matching probes and parallelism searches never call the real drain. */
public record AuraRequirement(Pool pool, int amount, List<String> tags) implements ConditionCapture, dev.mmcrextra.integration.SensorPlan.Admission {
    public enum Pool {
        VIS("vis"), FLUX("flux");
        public final ResourceLocation id;
        Pool(String name) { id = MMCRExtra.extraId(name); }
    }

    private static final Codec<Integer> POINTS = Codec.of(Codec.INT, Codec.DOUBLE.flatMap(n ->
            n >= 1 && n <= Integer.MAX_VALUE && n == Math.rint(n) ? DataResult.success(n.intValue())
                    : DataResult.error(() -> "Aura cost must be a positive whole number")));
    private static final RequirementType<AuraRequirement> VIS = definition(Pool.VIS);
    private static final RequirementType<AuraRequirement> FLUX = definition(Pool.FLUX);

    private static RequirementType<AuraRequirement> definition(Pool pool) {
        MapCodec<AuraRequirement> codec = RecordCodecBuilder.mapCodec(i -> i.group(
                ResourceLocation.CODEC.validate(v -> v.equals(pool.id) ? DataResult.success(v)
                        : DataResult.error(() -> "Expected " + pool.id)).fieldOf("type").forGetter(r -> r.pool.id),
                RecipeModifier.IO_TYPE_CODEC.validate(v -> v.isInput() ? DataResult.success(v)
                        : DataResult.error(() -> "Aura hatches only accept inputs"))
                        .optionalFieldOf("io", RecipeModifier.IOType.INPUT).forGetter(AuraRequirement::io),
                POINTS.fieldOf("amount").forGetter(AuraRequirement::amount),
                MachineRequirement.TAGS_CODEC.optionalFieldOf("tags", List.of()).forGetter(AuraRequirement::tags)
        ).apply(i, (id, io, amount, tags) -> new AuraRequirement(pool, amount, tags)));
        return new RequirementType.Definition<>(pool.id, codec, new Handler());
    }

    public AuraRequirement {
        Objects.requireNonNull(pool);
        if (amount < 1) throw new IllegalArgumentException("Non-positive aura cost");
        tags = List.copyOf(tags);
    }

    public static void register() {
        RequirementHandlerRegistry.register(VIS);
        RequirementHandlerRegistry.register(FLUX);
    }
    @Override public RequirementType<AuraRequirement> type() { return pool == Pool.VIS ? VIS : FLUX; }
    @Override public RecipeModifier.IOType io() { return RecipeModifier.IOType.INPUT; }
    @Override public boolean displaysIngredientSlot() { return false; }
    @Override public long batchAmount(int duration) { return amount; }
    @Override public Object batchIdentity(com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops) {
        return pool.id;
    }
    @Override public float consumptionProbability() { return 1F; }
    @Override public boolean searchAvailable() { return true; }

    private AuraTap tap(MachineCapability c) {
        Object target = c instanceof CorePortCapability core ? core.port : c;
        return target instanceof AuraTap tap && tap.pool() == pool ? tap : null;
    }
    @Override public boolean supportsPort(MachineCapability c, AsyncCapabilitySnapshot ignored) {
        return tap(c) != null;
    }

    // Only snapshot-local integers travel to the worker. MMCR subsequently calls the real handler
    // on the server thread to plan and commit a payment at the selected (possibly lower) parallelism.
    @Override public RecipeSearchSnapshot.Rule captureRule(int index, boolean partial, List<Integer> matching, Ports ports) {
        Map<Integer,Integer> free = new LinkedHashMap<>();
        for (int i : matching) {
            var tap = tap(ports.get(i));
            Object chunk = tap == null ? null : tap.chunk();
            if (chunk != null) free.putIfAbsent(ports.identity(chunk), tap.points());
        }
        return new RecipeSearchSnapshot.Rule(index, pool.id, RecipeSearchSnapshot.Kind.CONDITION,
                IOType.INPUT, 0L, 0.0, 1f, 1f, false, true, Set.of(), null, List.of(),
                BuiltinFailureReasons.MISSING_INPUT.id(), new Search(pool, amount, Collections.unmodifiableMap(free)));
    }

    private static final class Budget {
        final EnumMap<Pool,Map<Integer,Integer>> used = new EnumMap<>(Pool.class);
    }
    record Search(Pool pool, int cost, Map<Integer,Integer> points) implements CompatSearchValues.Condition {
        @Override public ResourceLocation reserve(RecipeSearchSnapshot.Rule rule, long parallel,
                long requested, long consumed, CompatSearchValues.Budget budget) {
            if (parallel < 1 || parallel > Long.MAX_VALUE / cost) return BuiltinFailureReasons.MISSING_INPUT.id();
            var used = budget.get(Budget.class, Budget::new).used.computeIfAbsent(pool, k -> new HashMap<>());
            long left = parallel * cost;
            for (var e : points.entrySet()) {
                int n = (int) Math.min(left, Math.max(0, e.getValue() - used.getOrDefault(e.getKey(), 0)));
                if (n > 0) used.merge(e.getKey(), n, Math::addExact);
                left -= n;
                if (left == 0) return null;
            }
            return BuiltinFailureReasons.MISSING_INPUT.id();
        }
    }

    private record Source(AuraTap tap, Object chunk) {
        int live() { return tap.chunk() == chunk ? tap.points() : 0; }
        int free(PlanningReservations reservations) {
            int live = live();
            return (int) Math.min(live, reservations.nativeAmount(chunk, tap.pool(), live));
        }
    }
    private record Draw(Source source, int amount, int cumulative) {}

    // A single precheck for all aura lines in this materialization avoids taking Vis when
    // the matching Flux disappeared after planning (or vice versa). Each line retains its
    // own native MMCR start-payment index, including when a paid job is resumed.
    private static final class Checks {
        static final PlanningReservations.StateKey<Checks> KEY = new PlanningReservations.StateKey<>() {
            @Override public Checks create() { return new Checks(); }
            @Override public Checks copy(Checks old) { return new Checks(); }
        };
        final List<Draw> draws = new ArrayList<>();
        boolean checked;
        boolean ready() {
            if (checked) return true;
            for (var draw : draws) if (draw.source.live() < draw.cumulative) return false;
            return checked = true;
        }
    }

    private static final class Payment implements NativeCapabilityOperation {
        private final List<Draw> draws;
        private final Checks checks;
        private final ExecutionStatus failure;
        private boolean done;
        Payment(List<Draw> draws, Checks checks, ExecutionStatus failure) {
            this.draws = draws;
            this.checks = checks;
            this.failure = failure;
        }
        @Override public CapabilityResult commit() {
            if (done) return CapabilityResult.successful();
            if (!checks.ready()) return CapabilityResult.failure(failure);
            for (var draw : draws) if (draw.source.live() < draw.amount) return CapabilityResult.failure(failure);
            for (int i = 0; i < draws.size(); ++i) {
                var draw = draws.get(i);
                if (!draw.source.tap.take(draw.amount)) {
                    for (int j = i - 1; j >= 0; --j) {
                        var previous = draws.get(j);
                        previous.source.tap.refund(previous.amount);
                    }
                    return CapabilityResult.failure(failure);
                }
            }
            done = true;
            return CapabilityResult.successful();
        }
    }

    private static final class Handler implements RequirementHandler<AuraRequirement> {
        @Override public RequirementExecutionPolicy execution(AuraRequirement r) {
            return RequirementExecutionPolicy.START_MATERIAL;
        }
        @Override public List<ResourceWakeup> resourceWakeups(AuraRequirement r) {
            var family = new CapabilityType(r.pool.id);
            return List.of(new ResourceWakeup(Set.of(BuiltinFailureReasons.MISSING_INPUT.id()),
                    WakeupReason.INPUT_AVAILABLE, k -> r.pool.id.equals(k) || family.equals(k)));
        }

        @Override public RequirementPlan plan(AuraRequirement r, List<MachineCapability> ports, PlanningContext ctx) {
            Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            var sources = new ArrayList<Source>();
            long available = 0;
            for (var cap : ports) {
                var tap = r.tap(cap);
                Object chunk = tap == null ? null : tap.chunk();
                if (chunk == null || !seen.add(chunk)) continue;
                var source = new Source(tap, chunk);
                sources.add(source);
                available = RequirementHandlerSupport.saturatingAdd(available, source.free(ctx.reservations()));
            }
            long limit = Math.min(ctx.requestedParallelism(), available / r.amount);
            if (limit <= 0) return RequirementHandlerSupport.blockedPlan(r, ctx, BuiltinFailureReasons.MISSING_INPUT);
            return RequirementHandlerSupport.deferredPlan(ctx, limit,
                    (count, reservations) -> allocate(r, sources, ctx, count, reservations, true),
                    RequirementHandlerSupport.reservationFactory((count, reservations) ->
                            allocate(r, sources, ctx, count, reservations, false)));
        }

        private static RequirementPlan.OperationPlan allocate(AuraRequirement r, List<Source> sources,
                PlanningContext ctx, long count, PlanningReservations res, boolean commit) {
            var failure = RequirementHandlerSupport.blocked(r, ctx, BuiltinFailureReasons.MISSING_INPUT,
                    Map.of("key", r.pool.id.toString(), "amount", Integer.toString(r.amount)));
            if (count < 1 || count > Long.MAX_VALUE / r.amount)
                return new RequirementPlan.OperationPlan(List.of(), failure);
            long remaining = count * r.amount;
            var draws = new ArrayList<Draw>();
            for (var source : sources) {
                int live = source.live();
                long free = Math.min(live, res.nativeAmount(source.chunk, r.pool, live));
                int n = (int) Math.min(remaining, free);
                if (n <= 0) continue;
                if (!res.reserveNativeExtract(source.chunk, r.pool, r.pool.id, r.pool.id, live, n))
                    return new RequirementPlan.OperationPlan(List.of(), failure);
                if (commit) draws.add(new Draw(source, n, live - (int)free + n));
                remaining -= n;
                if (remaining == 0) break;
            }
            if (remaining != 0) return new RequirementPlan.OperationPlan(List.of(), failure);
            if (!commit) return new RequirementPlan.OperationPlan(List.of(), null);
            var checks = res.state(Checks.KEY);
            checks.draws.addAll(draws);
            return new RequirementPlan.OperationPlan(List.of(new Payment(draws, checks, failure)), null);
        }
    }
}
