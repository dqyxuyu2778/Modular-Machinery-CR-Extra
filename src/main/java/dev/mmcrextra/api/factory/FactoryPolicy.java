package dev.mmcrextra.api.factory;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.recipe.FactoryRecipeThread;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;

/**
 * Extra restrictions for one machine and recipe pool. Callbacks must be read-only.
 * MMCR can probe several lanes and repeat checks while committing a payment.
 */
public final class FactoryPolicy {
    /** Immutable mode data. Return null from a selector while admission is disabled. */
    public record Selection(String laneId, ResourceLocation recipe) {
        public Selection {
            Objects.requireNonNull(recipe);
            if (laneId == null || laneId.isBlank()) throw new IllegalArgumentException("Empty lane ID");
        }

        /** Returns the original catalog object, or null when it is no longer present. */
        public MachineRecipe find(List<MachineRecipe> source, ResourceLocation pool) {
            for (var item : source) {
                if (item != null && recipe.equals(item.id()) && pool.equals(item.recipePoolId())) return item;
            }
            return null;
        }
    }

    private final Function<MachineControllerBlockEntity, Selection> selector;
    private final BiPredicate<MachineControllerBlockEntity, MachineRecipe> discovery;
    private final BiPredicate<FactoryRecipeThread, MachineRecipe> candidate;
    private final BiPredicate<FactoryRecipeThread, MachineRecipe> common;
    private final BiPredicate<MachineControllerBlockEntity, MachineRecipe> automatic;
    private final BiPredicate<MachineControllerBlockEntity, MachineRecipe> pattern;
    private final boolean needsInstalledLane;
    private final BiPredicate<MachineControllerBlockEntity, MachineRecipe> dynamic;

    private FactoryPolicy(Builder b) {
        selector = b.selector;
        discovery = b.discovery;
        candidate = b.candidate;
        common = b.common;
        automatic = b.automatic;
        pattern = b.pattern;
        needsInstalledLane = b.needsInstalledLane || selector != null;
        dynamic = b.dynamic;
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private Function<MachineControllerBlockEntity, Selection> selector;
        private BiPredicate<MachineControllerBlockEntity, MachineRecipe> discovery;
        private BiPredicate<FactoryRecipeThread, MachineRecipe> candidate;
        private BiPredicate<FactoryRecipeThread, MachineRecipe> common;
        private BiPredicate<MachineControllerBlockEntity, MachineRecipe> automatic;
        private BiPredicate<MachineControllerBlockEntity, MachineRecipe> pattern;
        private boolean needsInstalledLane;
        private BiPredicate<MachineControllerBlockEntity, MachineRecipe> dynamic;

        private Builder() {}

        /** Applied to both live discovery and native lane candidates. Never filters the catalog itself. */
        public Builder select(Function<MachineControllerBlockEntity, Selection> selector) {
            if (this.selector != null) throw new IllegalStateException("Duplicate selector");
            this.selector = Objects.requireNonNull(selector);
            return this;
        }

        /** Restricts ordinary discovery only. Use require() for a rule that must hold at payment. */
        public Builder discover(BiPredicate<MachineControllerBlockEntity, MachineRecipe> test) {
            discovery = append(discovery, test);
            return this;
        }

        /**
         * Filter concrete lanes after MMCR's own recipe set. An empty position is not a lane:
         * the buffered provider needs a matching installed lane unless dynamic eligibility is
         * declared with the two-argument overload. Eligible busy lanes still accept work.
         */
        public Builder candidates(BiPredicate<FactoryRecipeThread, MachineRecipe> test) {
            candidate = append(candidate, test);
            needsInstalledLane = true;
            return this;
        }

        /**
         * Use the same dynamic rule for a vacant position and an actual player lane.
         * No speculative FactoryRecipeThread is created during a read-only AE probe.
         */
        public Builder candidates(BiPredicate<FactoryRecipeThread, MachineRecipe> fixed,
                                  BiPredicate<MachineControllerBlockEntity, MachineRecipe> dynamic) {
            Objects.requireNonNull(fixed);
            this.dynamic = append(this.dynamic, dynamic);
            candidate = append(candidate, (lane, recipe) -> lane.isBaseThread() || lane.isCoreThread()
                    ? fixed.test(lane, recipe) : dynamic.test(lane.runtime().controller(), recipe));
            return this;
        }

        /** Restrict the native base lane and optionally permit MMCR's player-created lanes. */
        public Builder baseRecipes(Set<ResourceLocation> allowed, boolean allowDynamic) {
            var ids = Set.copyOf(allowed);
            needsInstalledLane |= !allowDynamic;
            candidate = append(candidate, (lane, recipe) -> lane.isBaseThread() ? ids.contains(recipe.id())
                    : lane.isCoreThread() || allowDynamic);
            return this;
        }

        /** Checked when choosing a lane and again on deferred native eligibility checks. */
        public Builder require(BiPredicate<FactoryRecipeThread, MachineRecipe> test) {
            common = append(common, test);
            return this;
        }

        /** Ordinary submissions, direct restarts and their delayed payment checks. */
        public Builder automatic(BiPredicate<MachineControllerBlockEntity, MachineRecipe> test) {
            automatic = append(automatic, test);
            return this;
        }

        /** Pattern reservation and the native reservation-owner recheck. */
        public Builder pattern(BiPredicate<MachineControllerBlockEntity, MachineRecipe> test) {
            pattern = append(pattern, test);
            return this;
        }

        private static <T> BiPredicate<T, MachineRecipe> append(BiPredicate<T, MachineRecipe> first,
                                                                BiPredicate<T, MachineRecipe> next) {
            return first == null ? Objects.requireNonNull(next) : first.and(next);
        }

        public FactoryPolicy build() { return new FactoryPolicy(this); }
    }

    List<MachineRecipe> filter(MachineControllerBlockEntity owner, FactoryRecipeThread lane,
                               ResourceLocation pool, List<MachineRecipe> source) {
        if (source.isEmpty()) return source;
        if (selector != null) {
            var selected = selector.apply(owner);
            if (selected == null || lane != null && !selected.laneId().equals(lane.laneId())) return List.of();
            var recipe = selected.find(source, pool);
            if (recipe == null || !matches(owner, lane, recipe)) return List.of();
            return source.size() == 1 ? source : List.of(recipe);
        }
        if (lane == null ? discovery == null : candidate == null) return source;
        if (source.size() == 1) return matches(owner, lane, source.getFirst()) ? source : List.of();
        // Native caches are immutable. Allocate only on the first exclusion.
        ArrayList<MachineRecipe> result = null;
        for (int i = 0; i < source.size(); i++) {
            var recipe = source.get(i);
            if (!matches(owner, lane, recipe)) {
                if (result == null) {
                    result = new ArrayList<>(source.size() - 1);
                    for (int j = 0; j < i; j++) result.add(source.get(j));
                }
            } else if (result != null) result.add(recipe);
        }
        return result == null ? source : List.copyOf(result);
    }

    private boolean matches(MachineControllerBlockEntity owner, FactoryRecipeThread lane, MachineRecipe recipe) {
        return lane == null ? discovery == null || discovery.test(owner, recipe)
                : candidate == null || candidate.test(lane, recipe);
    }

    boolean permits(FactoryRecipeThread lane, MachineRecipe recipe, boolean patternOwner) {
        // Every bound start has just passed FactoryRecipeThread.acceptsPatternRecipe(), including
        // the live selector and MMCR's versioned recipe set. Only evaluate extra start conditions here.
        return (common == null || common.test(lane, recipe))
                && (!patternOwner || pattern == null || pattern.test(lane.runtime().controller(), recipe));
    }

    boolean acceptsPattern(MachineControllerBlockEntity owner, MachineRecipe recipe) {
        if (selector != null) {
            var selected = selector.apply(owner);
            if (selected == null || !selected.recipe().equals(recipe.id())) return false;
        }
        if (!permitsSource(owner, recipe, true)) return false;
        if (allowsVacancy(owner, recipe) || owner == null || !owner.hasFactoryController()) return true;
        return owner instanceof FactoryControl control && control.mmcrExtra$checkFixedLanes(recipe);
    }

    boolean allowsVacancy(MachineControllerBlockEntity owner, MachineRecipe recipe) {
        return !needsInstalledLane && (dynamic == null || dynamic.test(owner, recipe));
    }

    boolean permitsSource(MachineControllerBlockEntity owner, MachineRecipe recipe, boolean fromPattern) {
        var test = fromPattern ? pattern : automatic;
        return test == null || test.test(owner, recipe);
    }
}
