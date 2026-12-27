package dev.mmcrextra.integration;

import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy;
import cn.howxu.mmcr.internal.recipe.InputValidationOperation;
import cn.howxu.mmcr.util.IOType;
import dev.mmcrextra.integration.optical.OpticalRequirement;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SensorObservationTest {
    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    static final class Sensor {
        boolean lit;
        int reads;
    }

    record View(CapabilityType type, CapabilityDirections directions, List<String> tags) implements CapabilityView {}

    record Terminal(Sensor sensor, ResourceLocation family, IOType direction, List<String> tags)
            implements MachineCapability {
        @Override public CapabilityType type() { return new CapabilityType(family); }
        @Override public CapabilityDirections directions() { return CapabilityDirections.of(direction); }
        @Override public CapabilityView view() { return new View(type(), directions(), tags); }
        @Override public CapabilityOperation prepare(CapabilityRequest value) {
            throw new AssertionError("A sensor must never pay materials");
        }
    }

    static final class Check extends SensorPlan.Observation<OpticalRequirement, Sensor> {
        int failures;
        @Override protected Sensor sensor(MachineCapability cap) { return ((Terminal)cap).sensor; }
        @Override protected boolean matches(OpticalRequirement condition, Sensor sensor) {
            sensor.reads++;
            return sensor.lit;
        }
        @Override protected Map<String,String> failureDetails(OpticalRequirement condition) {
            failures++;
            return Map.of("condition", "optical_beam", "beam_type", condition.beamType());
        }
    }

    private static OpticalRequirement condition() {
        return new OpticalRequirement("visible", 1, "any", -1, "any", List.of(), List.of("lens"));
    }

    @Test void nativePreflightRespectsFamilyDirectionAndTagsAndAvoidsPreparingOperations() {
        var condition = condition();
        var lit = new Sensor();
        lit.lit = true;
        var check = new Check();
        var ctx = new PlanningContext(8, 5);
        var wrong = List.<MachineCapability>of(
                new Terminal(lit, OpticalRequirement.ID, IOType.OUTPUT, List.of("lens")),
                new Terminal(lit, OpticalRequirement.ID, IOType.INPUT, List.of("other")),
                new Terminal(lit, ResourceLocation.parse("test:other"), IOType.INPUT, List.of("lens")));
        assertFalse(check.checkStart(condition, wrong, ctx).success());
        assertEquals(0, lit.reads);
        var right = new Terminal(lit, OpticalRequirement.ID, IOType.INPUT, List.of("lens"));
        assertTrue(check.checkStart(condition, List.of(right), ctx).success());
        assertEquals(1, lit.reads);
        assertEquals(1, check.failures);
        assertEquals(RequirementExecutionPolicy.PREFLIGHT_INPUT, check.execution(condition));
        assertEquals(Map.of("condition", "optical_beam", "beam_type", "visible"),
                new OpticalRequirement.Handler().plan(condition, List.of(), ctx).failure().details());
    }

    @Test void planPreflightAndCommitReadLiveValuesAndPreservePositionAndFailureMetadata() {
        var first = new Sensor();
        var second = new Sensor();
        second.lit = true;
        var a = new Terminal(first, OpticalRequirement.ID, IOType.INPUT, List.of("lens"));
        var b = new Terminal(second, OpticalRequirement.ID, IOType.INPUT, List.of("lens"));
        var caps = List.<MachineCapability>of(a, a, b, b, a);
        var ctx = new PlanningContext(8, 3);
        var check = new Check();
        var condition = condition();
        var plan = check.plan(condition, caps, ctx).preparedAt(8);
        assertEquals(1, first.reads);
        assertEquals(1, second.reads);
        assertEquals(0, check.failures);
        assertTrue(check.checkStart(condition, caps, ctx).success());
        assertEquals(0, check.failures);
        assertNull(plan.reserve(3, new PlanningReservations()));
        var prefix = plan.materialize(3, new PlanningReservations(), null);
        assertEquals(3, prefix.maxParallelism());
        assertEquals(1, prefix.operations().size());
        var operation = assertInstanceOf(InputValidationOperation.class, prefix.operations().getFirst());
        second.lit = false;
        var failed = operation.commit();
        assertFalse(failed.success());
        assertEquals(3, first.reads);
        assertEquals(3, second.reads);
        assertEquals(1, check.failures);
        assertEquals(BuiltinFailureReasons.MISSING_INPUT, failed.status().reason());
        assertEquals(3, failed.status().failure().trace().frames().getFirst().requirementIndex());
        assertEquals(Map.of("condition", "optical_beam", "beam_type", "visible"), failed.status().details());
        assertFalse(check.checkStart(condition, caps, ctx).success());
        first.lit = true;
        assertTrue(operation.commit().success());
        assertEquals(5, first.reads);
        assertEquals(4, second.reads);
    }
}
