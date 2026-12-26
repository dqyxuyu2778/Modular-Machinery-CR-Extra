package dev.mmcrextra.integration;

import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.plan.CapabilityResult;
import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandler;
import cn.howxu.mmcr.internal.recipe.RequirementPlanner;
import cn.howxu.mmcr.api.capability.plan.RequirementPlan;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandlerSupport;
import cn.howxu.mmcr.internal.recipe.InputValidationOperation;

import java.util.List;

/** Plan only observations. The MMCR start fence runs before irreversible inventory writes. */
public final class SensorPlan {
    private SensorPlan() {}

    /** Dedicated sensors are not startup payments. MMCR invokes checkStart again after prefetch. */
    public interface Handler<R extends MachineRequirement> extends RequirementHandler<R> {
        @Override
        default RequirementExecutionPolicy execution(R requirement) {
            return RequirementExecutionPolicy.PREFLIGHT_INPUT;
        }

        @Override
        default CapabilityResult checkStart(R value, List<MachineCapability> ports, PlanningContext context) {
            return preflight(this, value, ports, context);
        }
    }

    /** checkStart receives every port. Match family, direction and tags again using MMCR. */
    public static <R extends MachineRequirement> CapabilityResult preflight(RequirementHandler<R> handler, R value,
            List<MachineCapability> ports, PlanningContext context) {
        var matching = RequirementPlanner.matchingCapabilities(value, ports);
        var plan = handler.plan(value, matching, context);
        if (plan.failure() != null) return CapabilityResult.failure(plan.failure());
        if (plan.maxParallelism() < context.requestedParallelism())
            return CapabilityResult.failure(RequirementHandlerSupport.blocked(value, context, BuiltinFailureReasons.MISSING_INPUT));
        return CapabilityResult.successful();
    }

    public static RequirementPlan deferred(PlanningContext context, InputValidationOperation check) {
        // MMCR 0.2.6 cannot scale a fixed InputValidationOperation to a smaller payable
        // prefix. Let its planner select the prefix before exposing the read-only preflight.
        return RequirementHandlerSupport.deferredPlan(context, context.requestedParallelism(),
                (count, reservations) -> new RequirementPlan.OperationPlan(List.of(check), null));
    }
}
