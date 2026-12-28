package dev.mmcrextra.integration;

import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.plan.CapabilityResult;
import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import cn.howxu.mmcr.api.capability.status.ExecutionStatus;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandler;
import cn.howxu.mmcr.internal.recipe.RequirementPlanner;
import cn.howxu.mmcr.api.capability.plan.RequirementPlan;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandlerSupport;
import cn.howxu.mmcr.internal.recipe.InputValidationOperation;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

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

    /** Opt in only to the read-only, material-free hosted-pattern probe.
     * This marker makes no assertion about how a real start pays for the requirement.
     */
    public interface Admission {
        default boolean checksPatternAdmission() { return true; }
    }

    /** Project a capability to an actual Extra port, without loading optional integrations. */
    public static <P extends CorePortEntity> P port(MachineCapability capability, Class<P> type) {
        return capability instanceof CorePortCapability c && type.isInstance(c.port) ? type.cast(c.port) : null;
    }

    /** A read-only condition satisfied by any matching physical sensor.
     * Only port identities survive planning. Never retain readings across a check or commit.
     */
    public abstract static class Observation<R extends MachineRequirement, P> implements Handler<R> {
        /** Return null for capabilities that cannot supply this observation. */
        protected abstract P sensor(MachineCapability capability);
        protected abstract boolean matches(R condition, P sensor);
        protected abstract Map<String, String> failureDetails(R condition);

        /** Final checks may need fresher data than a read-only quote. Each native preflight
         * gets its own reservations. A delayed commit (null pass) must never use the quote's. */
        protected boolean matchesLive(R condition, P sensor, @Nullable PlanningContext pass) {
            return matches(condition, sensor);
        }

        private List<P> sensors(List<MachineCapability> capabilities) {
            P first = null;
            ArrayList<P> ports = null;
            IdentityHashMap<P, Boolean> seen = null;
            for (int i = 0; i < capabilities.size(); i++) {
                P next = sensor(capabilities.get(i));
                if (next == null || next == first) continue;
                if (first == null) {
                    first = next;
                    continue;
                }
                if (ports == null) {
                    ports = new ArrayList<>(Math.min(8, capabilities.size()));
                    ports.add(first);
                    seen = new IdentityHashMap<>(4);
                }
                if (seen.put(next, Boolean.TRUE) == null) ports.add(next);
            }
            // A single sensor needs neither an identity map nor a growable list.
            return ports != null ? ports : first == null ? List.of() : List.of(first);
        }

        private boolean passes(R condition, List<P> ports, boolean live, @Nullable PlanningContext pass) {
            for (int i = 0; i < ports.size(); i++) {
                P port = ports.get(i);
                if (port instanceof CorePortEntity entity && entity.isRemoved()) continue;
                if (live ? matchesLive(condition, port, pass) : matches(condition, port)) return true;
            }
            return false;
        }

        /** Allows a sensor to explain a rejected observation using the frame it just sampled. */
        protected ExecutionStatus blocked(R condition, List<P> ports, PlanningContext context) {
            return RequirementHandlerSupport.blocked(condition, context, BuiltinFailureReasons.MISSING_INPUT,
                    failureDetails(condition));
        }

        private CapabilityResult validate(R condition, List<P> ports, PlanningContext context, boolean start) {
            return passes(condition, ports, true, start ? context : null) ? CapabilityResult.successful()
                    : CapabilityResult.failure(blocked(condition, ports, context));
        }

        @Override public final CapabilityResult checkStart(R condition, List<MachineCapability> ports, PlanningContext context) {
            // MMCR passes the complete capability list here. Repeat native family, direction and tag routing.
            return validate(condition, sensors(RequirementPlanner.matchingCapabilities(condition, ports)), context, true);
        }

        @Override public RequirementPlan plan(R condition, List<MachineCapability> capabilities, PlanningContext context) {
            var ports = sensors(capabilities);
            if (!passes(condition, ports, false, null)) return new RequirementPlan(
                    context.requirementIndex(), 0L, List.of(), blocked(condition, ports, context));
            return deferred(context, new InputValidationOperation(() -> validate(condition, ports, context, false)));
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
