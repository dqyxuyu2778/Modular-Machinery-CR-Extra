package dev.mmcrextra.factory;

import cn.howxu.mmcr.api.capability.CapabilitySnapshot;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.api.recipe.CraftingContext;
import cn.howxu.mmcr.api.recipe.InputScope;
import cn.howxu.mmcr.api.recipe.RecipeSearchResult;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandlerSupport.Sampling;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.List;

/** Server-side, one native discovery batch only. Search found one unit per match.
 * Query MMCR for the amount affordable in that same input scope. No work, hooks,
 * withdrawals or random consumption rolls are committed by this read-only pass.
 */
public final class FactoryOffers {
    private final List<RecipeSearchResult> matches;
    private final FairShare shares;
    private int cursor;

    public FactoryOffers(MachineControllerBlockEntity controller, List<RecipeSearchResult> matches, long capacity) {
        this.matches = matches;
        long[] demand = new long[matches.size()];
        var runtime = controller.recipeRuntime();
        CapabilitySnapshot capabilities = null;
        List<RecipeModifier> modifiers = null;
        CraftingContext probe = null;
        InputScope previousScope = null;
        var components = controller.componentRuntime();
        var currentModifiers = components.modifierList();
        // EffectiveRecipeResolver resolves this flag privately. It is the same override
        // for the entire batch. A veto wins even if a hatch requested parallelization.
        Boolean override = parallelOverride(currentModifiers);
        for (int i = 0; i < matches.size(); i++) {
            var match = matches.get(i);
            var recipe = match.recipe();
            if (recipe == null || runtime.occupied(recipe.id())) continue;
            if (capacity == 1L || !(override == null ? recipe.isParallelized() : override)) {
                demand[i] = 1;
                continue;
            }
            if (capabilities == null) {
                capabilities = components.capabilitySnapshot();
                modifiers = MachineModifier.recipeModifiers(currentModifiers);
            }
            var scope = match.planningResult().plan().inputScope();
            // Each planInputs call creates its own planner and reservations. Only the immutable
            // routing inputs are common to consecutive matches in the same input scope.
            if (probe == null || !scope.equals(previousScope)) {
                probe = new CraftingContext(capabilities, modifiers, scope, Sampling.nominalInputs());
                previousScope = scope;
            }
            var planned = probe.planInputs(recipe, capacity);
            if (planned.successful() && planned.plan() != null)
                demand[i] = Math.min(capacity, planned.plan().parallelism());
        }
        shares = new FairShare(demand);
    }

    static Boolean parallelOverride(List<MachineModifier> modifiers) {
        Boolean enabled = null;
        for (int i = 0; i < modifiers.size(); i++) {
            if (modifiers.get(i) instanceof MachineModifier.Parallelized value) {
                if (!value.value()) return false;
                enabled = true;
            }
        }
        return enabled;
    }

    public long next(RecipeSearchResult match, long room) {
        int index = find(matches, cursor, match);
        if (index < 0) return 0;
        cursor = index + 1;
        return shares.offer(index, room);
    }

    // MMCR Round walks this exact list in order, skipping newly occupied recipes.
    // Keep identity matching and a fallback for callers that explicitly revisit an offer.
    static int find(List<RecipeSearchResult> offers, int cursor, RecipeSearchResult match) {
        for (int i = cursor; i < offers.size(); i++) if (offers.get(i) == match) return i;
        for (int i = 0; i < cursor; i++) if (offers.get(i) == match) return i;
        return -1;
    }
}
