package dev.mmcrextra.factory;

import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.api.recipe.CraftingContext;
import cn.howxu.mmcr.api.recipe.RecipeSearchResult;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandlerSupport.Sampling;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.List;

/** Server-side, one native discovery batch only. Search found one unit per match.
 * Query MMCR for the amount affordable in that same input scope. No work, hooks,
 * withdrawals or random consumption rolls are committed by this read-only pass.
 */
public final class FactoryOffers {
    private final List<RecipeSearchResult> matches;
    private final long[] demand;

    public FactoryOffers(MachineControllerBlockEntity controller, List<RecipeSearchResult> matches, long capacity) {
        this.matches = matches;
        demand = new long[matches.size()];
        var components = controller.componentRuntime();
        var capabilities = components.capabilitySnapshot();
        var modifiers = MachineModifier.recipeModifiers(components.modifierList());
        for (int i = 0; i < matches.size(); i++) {
            var match = matches.get(i);
            var recipe = match.recipe();
            if (recipe == null || controller.recipeRuntime().occupied(recipe.id())) continue;
            if (!recipe.isParallelized() || capacity == 1L) {
                demand[i] = 1;
                continue;
            }
            var scope = match.planningResult().plan().inputScope();
            var probe = new CraftingContext(capabilities, modifiers, scope, Sampling.nominalInputs());
            var planned = probe.planInputs(recipe, capacity);
            if (planned.successful() && planned.plan() != null)
                demand[i] = Math.min(capacity, planned.plan().parallelism());
        }
    }

    public long next(RecipeSearchResult match, long room) {
        for (int i = 0; i < matches.size(); i++) {
            if (matches.get(i) == match) return FairShare.next(demand, i, room);
        }
        return 0;
    }
}
