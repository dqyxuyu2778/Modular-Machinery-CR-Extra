package dev.mmcrextra.integration;

import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.capability.plan.PlanningReservations;
import cn.howxu.mmcr.api.capability.plan.RequirementPlan;
import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier.IOType;
import cn.howxu.mmcr.api.recipe.requirement.RequirementType;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ContinuousSpellPlanTest {
    private static ResourceLocation family;
    private static RequirementType<CoreRequirement> fixture;

    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        family = ResourceLocation.parse("mmcr_extra:spell");
        // Failure metadata needs the ID even when Iron's is intentionally absent from this classpath.
        if (!CoreRequirement.TYPES.containsKey(family)) {
            fixture = new RequirementType.Definition<>(family, CoreRequirement.CODEC, new CoreRequirement.Handler());
            CoreRequirement.TYPES.put(family, fixture);
        }
    }

    @AfterAll static void cleanup() {
        if (fixture != null && CoreRequirement.TYPES.get(family) == fixture) CoreRequirement.TYPES.remove(family);
    }

    static final class Cast implements SpellControl {
        boolean busy;
        int starts;
        ResourceLocation last;

        @Override public boolean canCast(ResourceLocation key, int level, boolean continuous) {
            return !busy && level == 2 && continuous;
        }
        @Override public boolean start(ResourceLocation key, int level, boolean continuous) {
            if (!canCast(key, level, continuous)) return false;
            starts++;
            last = key;
            busy = true;
            return true;
        }
        // Distinct ports that compare equal must still have independent native budgets.
        @Override public boolean equals(Object other) { return other instanceof Cast; }
        @Override public int hashCode() { return 1; }
    }

    private static CoreRequirement spell(String key) {
        return new CoreRequirement(family, IOType.OUTPUT, ResourceLocation.parse(key),
                1, 0, Double.MAX_VALUE, 2, true, List.of());
    }

    private static RequirementPlan quote(String id, int index, List<Cast> ports, PlanningReservations budget) {
        return ContinuousSpellPlan.plan(spell(id), ports, new PlanningContext(1, index, false, budget), cast -> cast);
    }

    @Test void twoAliasesOfOnePortBlockTheSecondOutputBeforeEitherStarts() {
        var a = new Cast();
        var ports = List.of(a, a);
        var base = new PlanningReservations();
        var first = quote("test:first", 0, ports, base);
        var second = quote("test:second", 1, ports, base);
        var trial = base.copy();
        assertTrue(first.successful());
        assertEquals(1L, first.maxParallelism());
        assertNull(first.reserve(1, trial));
        var failure = second.reserve(1, trial);
        assertNotNull(failure);
        assertEquals(BuiltinFailureReasons.MISSING_OUTPUT, failure.reason());
        assertEquals(Map.of("key", "test:second"), failure.details());
        assertFalse(quote("test:first", 1, ports, trial).successful());
        assertFalse(second.materialize(1, trial.copy(), null).successful());
        assertNull(second.reserve(1, base.copy()));
        assertEquals(0, a.starts);
    }

    @Test void fixedFinishUsesEachPortsOwnBudgetAndCommitsOnlyAfterFullPlanning() {
        var a = new Cast();
        var b = new Cast();
        var ports = List.of(a, a, b);
        var trial = new PlanningReservations();
        // Same two passes as MMCR RequirementPlanner.planBoundInputs.
        var beforeFirst = trial.copy();
        var first = quote("test:first", 2, ports, trial);
        assertNull(first.reserve(1, trial));
        var beforeSecond = trial.copy();
        var second = quote("test:second", 3, ports, trial);
        assertNull(second.reserve(1, trial));
        assertFalse(quote("test:third", 4, ports, trial).successful());
        var opA = first.materialize(1, beforeFirst, null).operations().getFirst();
        var opB = second.materialize(1, beforeSecond, null).operations().getFirst();
        assertEquals(0, a.starts + b.starts);
        assertTrue(opA.commit().success());
        assertTrue(opB.commit().success());
        assertEquals(ResourceLocation.parse("test:first"), a.last);
        assertEquals(ResourceLocation.parse("test:second"), b.last);
        assertEquals(1, a.starts);
        assertEquals(1, b.starts);
    }

    @Test void separatePlanningBranchesSelectAgainAndKeepNativeCastValidation() {
        var a = new Cast();
        var b = new Cast();
        var base = new PlanningReservations();
        var ports = List.of(a, b);
        var first = quote("test:first", 0, ports, base);
        var second = quote("test:first", 1, ports, base);
        assertNotNull(first.reserve(2, base.copy()));
        assertFalse(first.materialize(2, base.copy(), null).successful());
        var finalPass = base.copy();
        var opA = first.materialize(1, finalPass, null).operations().getFirst();
        var opB = second.materialize(1, finalPass, null).operations().getFirst();
        assertEquals(0, a.starts + b.starts);
        a.busy = true;
        assertFalse(opA.commit().success());
        assertEquals(0, a.starts + b.starts);
        assertTrue(opB.commit().success());
        assertEquals(1, b.starts);
        assertFalse(quote("test:retry", 0, ports, base).successful());
        b.busy = false;
        assertTrue(quote("test:retry", 0, ports, base).successful());
    }

    @Test void routingCannotInventAMissingPort() {
        var nativeHandler = new CoreRequirement.Handler();
        var empty = nativeHandler.plan(spell("test:empty"), List.of(), new PlanningContext(1, 7));
        assertFalse(empty.successful());
        assertEquals(BuiltinFailureReasons.MISSING_OUTPUT, empty.failure().reason());
        assertEquals(Map.of("key", "test:empty"), empty.failure().details());
    }
}
