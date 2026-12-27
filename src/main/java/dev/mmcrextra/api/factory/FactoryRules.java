package dev.mmcrextra.api.factory;

import cn.howxu.mmcr.api.machine.FactoryThreadSpec;
import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.block.MachineControllerBlock;
import cn.howxu.mmcr.internal.recipe.FactoryRecipeThread;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;

/**
 * Startup registration for MMCR factories. Each registration belongs to one machine.
 * Store IDs and stateless callbacks only. Never capture a world, controller or live recipe.
 */
public final class FactoryRules {
    private static final Map<ResourceLocation, FactoryRules> MACHINES = new ConcurrentHashMap<>();
    private final List<FactoryThreadSpec> fallback;
    private final int limit;
    private final Map<ResourceLocation, FactoryPolicy> pools;
    private final Predicate<MachineControllerBlockEntity> pause;
    private final Predicate<MachineControllerBlockEntity> wakeOnOutput;

    private FactoryRules(Builder b) {
        fallback = List.copyOf(b.fallback);
        limit = b.limit;
        pools = Map.copyOf(b.pools);
        pause = b.pause;
        wakeOnOutput = b.wakeOnOutput;
    }

    public static Builder machine(ResourceLocation machine) { return new Builder(machine); }

    public static final class Builder {
        private final ResourceLocation machine;
        private List<FactoryThreadSpec> fallback = List.of();
        private int limit = Integer.MAX_VALUE;
        private final Map<ResourceLocation, FactoryPolicy> pools = new HashMap<>();
        private Predicate<MachineControllerBlockEntity> pause;
        private Predicate<MachineControllerBlockEntity> wakeOnOutput;

        private Builder(ResourceLocation machine) { this.machine = Objects.requireNonNull(machine); }

        /** Named lanes only. The native base lane is implicit. MMCR's non-empty declarations win. */
        public Builder fallbackThreads(List<FactoryThreadSpec> threads) {
            fallback = List.copyOf(threads);
            return this;
        }

        /** A ceiling. Declare the actual number of lanes with MMCR's factoryThreads/threadLimit. */
        public Builder limit(int max) {
            if (max < 1) throw new IllegalArgumentException("Factory limit must be positive");
            limit = Math.min(limit, max);
            return this;
        }

        public Builder pool(ResourceLocation pool, FactoryPolicy policy) {
            if (pools.putIfAbsent(Objects.requireNonNull(pool), Objects.requireNonNull(policy)) != null)
                throw new IllegalArgumentException("Duplicate factory pool " + pool + " for " + machine);
            return this;
        }

        /** Optional machine-wide pause in addition to physical redstone power. */
        public Builder pauseWhen(Predicate<MachineControllerBlockEntity> condition) {
            pause = pause == null ? Objects.requireNonNull(condition) : pause.or(condition);
            return this;
        }

        /** Request fresh discovery when output space opens on an idle controller. */
        public Builder wakeOnOutputWhen(Predicate<MachineControllerBlockEntity> condition) {
            wakeOnOutput = wakeOnOutput == null ? Objects.requireNonNull(condition) : wakeOnOutput.or(condition);
            return this;
        }

        public void register() {
            if (MACHINES.putIfAbsent(machine, new FactoryRules(this)) != null)
                throw new IllegalStateException("Duplicate factory rules for " + machine);
        }
    }

    /** Physical controller identity also works during load and avoids building a runtime snapshot. */
    public static ResourceLocation machineId(MachineControllerBlockEntity owner) {
        return owner != null && owner.getBlockState().getBlock() instanceof MachineControllerBlock block
                ? block.machineId() : null;
    }

    private static FactoryRules lookup(ResourceLocation machine) {
        return machine == null ? null : MACHINES.get(machine);
    }

    public static boolean registered(ResourceLocation machine) { return lookup(machine) != null; }

    static FactoryPolicy policy(ResourceLocation machine, ResourceLocation pool) {
        FactoryRules rules = lookup(machine);
        return rules == null || pool == null ? null : rules.pools.get(pool);
    }

    public static List<FactoryThreadSpec> threads(ResourceLocation machine, List<FactoryThreadSpec> nativeThreads) {
        if (!nativeThreads.isEmpty()) return nativeThreads;
        var rules = lookup(machine);
        if (rules == null) return nativeThreads;
        var declared = dev.mmcrextra.factory.FactoryThreadDeclarations.forMachine(machine);
        if (!declared.isEmpty()) return declared;
        return rules.fallback.isEmpty() ? nativeThreads : rules.fallback;
    }

    public static int limit(ResourceLocation machine, int nativeLimit) {
        var rules = lookup(machine);
        return rules == null ? nativeLimit : Math.min(nativeLimit, rules.limit);
    }

    public static boolean paused(MachineControllerBlockEntity owner) {
        var rules = lookup(machineId(owner));
        return rules != null && rules.pause != null && rules.pause.test(owner);
    }

    public static boolean wakeOnOutput(MachineControllerBlockEntity owner) {
        var rules = lookup(machineId(owner));
        return rules != null && rules.wakeOnOutput != null && rules.wakeOnOutput.test(owner);
    }

    /** The native controller catalog and native lane candidates are each scoped to one current pool. */
    public static List<MachineRecipe> filter(MachineControllerBlockEntity owner, FactoryRecipeThread lane,
                                             List<MachineRecipe> source) {
        if (source.isEmpty() || MACHINES.isEmpty()) return source;
        var pool = source.getFirst().recipePoolId();
        var policy = policy(machineId(owner), pool);
        return policy == null ? source : policy.filter(owner, lane, pool, source);
    }

    public static boolean permits(FactoryRecipeThread lane, MachineRecipe recipe, boolean patternOwner) {
        if (MACHINES.isEmpty()) return true;
        var policy = policy(machineId(lane.runtime().controller()), recipe.recipePoolId());
        return policy == null || policy.permits(lane, recipe, patternOwner);
    }

    /** Pre-admission for hosted and buffered patterns. A busy eligible machine may still queue. */
    public static boolean acceptsPattern(MachineControllerBlockEntity owner, MachineRecipe recipe) {
        if (MACHINES.isEmpty()) return true;
        var policy = policy(machineId(owner), recipe.recipePoolId());
        return policy == null || policy.acceptsPattern(owner, recipe);
    }

    public static boolean permitsSource(FactoryRecipeThread lane, MachineRecipe recipe, boolean fromPattern) {
        if (MACHINES.isEmpty()) return true;
        var owner = lane.runtime().controller();
        var policy = policy(machineId(owner), recipe.recipePoolId());
        return policy == null || policy.permitsSource(owner, recipe, fromPattern);
    }
}
