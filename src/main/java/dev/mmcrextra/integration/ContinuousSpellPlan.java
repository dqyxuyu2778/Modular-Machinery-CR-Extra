package dev.mmcrextra.integration;

import cn.howxu.mmcr.api.capability.plan.CapabilityResult;
import cn.howxu.mmcr.api.capability.plan.NativeCapabilityOperation;
import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.capability.plan.PlanningReservations;
import cn.howxu.mmcr.api.capability.plan.RequirementPlan;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandlerSupport;
import java.util.List;
import java.util.function.Function;

/** One concurrent cast per physical casting port. MMCR owns every trial and commit. */
final class ContinuousSpellPlan {
    private ContinuousSpellPlan() {}

    static <P> RequirementPlan plan(CoreRequirement spell, List<P> routed, PlanningContext context,
                                    Function<P, SpellControl> control) {
        if (select(spell, routed, control, context.reservations(), false) == null)
            return new RequirementPlan(context.requirementIndex(), 0, List.of(),
                    CoreRequirement.blocked(spell, context));

        // MMCR trials and materializes against separate copies of the preceding reservations.
        // Resolve in native routing order on each branch. Never capture the first port from the quote.
        return RequirementHandlerSupport.deferredPlan(context, 1, (count, reservations) -> {
            var cast = count == 1 ? select(spell, routed, control, reservations, true) : null;
            if (cast == null)
                return new RequirementPlan.OperationPlan(List.of(), CoreRequirement.blocked(spell, context));
            NativeCapabilityOperation operation = () ->
                    cast.start(spell.key(), spell.spellLevel(), true) ? CapabilityResult.successful()
                            : CapabilityResult.failure(CoreRequirement.blocked(spell, context));
            return new RequirementPlan.OperationPlan(List.of(operation), null);
        }, (count, reservations) -> count == 1 && select(spell, routed, control, reservations, true) != null
                ? null : CoreRequirement.blocked(spell, context));
    }

    private static <P> SpellControl select(CoreRequirement spell, List<P> routed, Function<P, SpellControl> control,
                                          PlanningReservations plan, boolean reserve) {
        for (int i = 0; i < routed.size(); i++) {
            var cast = control.apply(routed.get(i));
            if (cast == SpellControl.NONE || plan.valueAvailable(cast, 1, 0, true) == 0
                    || !cast.canCast(spell.key(), spell.spellLevel(), true)) continue;
            // Identity is the hatch's unique SpellControl, shared across aliases and spell IDs.
            if (!reserve || plan.reserveValueTotal(cast, 1, 0, 1, true)) return cast;
        }
        return null;
    }
}
