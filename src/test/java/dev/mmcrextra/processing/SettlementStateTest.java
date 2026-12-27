package dev.mmcrextra.processing;

import cn.howxu.mmcr.api.machine.definition.RecipeStartContext;
import cn.howxu.mmcr.api.recipe.ActiveMachineRecipe;
import cn.howxu.mmcr.api.recipe.MachineRecipeBuilder;
import cn.howxu.mmcr.api.recipe.requirement.RequirementHandlerRegistry;
import cn.howxu.mmcr.internal.registration.MachineRecipeConverter;
import cn.howxu.mmcr.internal.runtime.RecipeCommitLedger;
import dev.mmcrextra.api.processing.SettlementHook;
import dev.mmcrextra.api.processing.SettlementRules;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SettlementStateTest {
    static final ResourceLocation OWNER = ResourceLocation.parse("test:settlement_owner");
    static final ResourceLocation RECIPE = ResourceLocation.parse("test:paid_output");

    @BeforeAll static void boot() {
        net.minecraft.SharedConstants.tryDetectVersion();
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        if (net.neoforged.fml.ModList.get() == null) net.neoforged.fml.ModList.of(List.of(), List.of());
        net.minecraft.server.Bootstrap.bootStrap();
        RequirementHandlerRegistry.registerBuiltIns();
    }

    private static ActiveMachineRecipe finishing() {
        var spec = MachineRecipeBuilder.recipe(RECIPE).recipePool(OWNER).duration(2).inputEnergy(1).build();
        var recipe = MachineRecipeConverter.toRecipe(spec, Map.of(), Map.of()).withId(RECIPE);
        var order = new ActiveMachineRecipe(recipe, 1, new RecipeStartContext(recipe, 1, 1).snapshot());
        order.setInputConsumptionPlan(new ActiveMachineRecipe.InputConsumptionPlan(List.of(0)));
        order.beginFinishCommit();
        return order;
    }

    @Test void routesAreExactAndCannotSilentlyReplaceAnOwner() {
        SettlementHook hook = (lane, order, current) -> true;
        SettlementRules.register(OWNER, RECIPE, hook);
        assertSame(hook, SettlementRules.find(OWNER, RECIPE));
        assertNull(SettlementRules.find(OWNER.withSuffix("_other"), RECIPE));
        assertNull(SettlementRules.find(OWNER, RECIPE.withSuffix("_other")));
        assertThrows(IllegalArgumentException.class,
                () -> SettlementRules.register(OWNER, RECIPE, (lane, order, current) -> false));
        assertSame(hook, SettlementRules.find(OWNER, RECIPE));
    }

    @Test void onlyTerminalFailureRetainsTheNativeOrderAndItsLedgerThroughReload() {
        var order = finishing();
        var payment = new RecipeCommitLedger();
        payment.settleTick(order.getTick(), true);
        var calls = new AtomicInteger();
        assertFalse(SettlementState.settle(order, payment, () -> { calls.incrementAndGet(); return true; }));
        assertEquals(0, calls.get());
        assertFalse(SettlementState.pending(order));
        payment.beginNativeExecution();
        payment.markOutputPaid();
        assertFalse(SettlementState.settle(order, payment, () -> {
            assertTrue(SettlementState.pending(order));
            return false;
        }));
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var recipeTag = new CompoundTag();
        var runtimeTag = new CompoundTag();
        order.serialize(recipeTag, registries);
        payment.save(runtimeTag);
        var restored = ActiveMachineRecipe.from(recipeTag, registries);
        assertNotNull(restored);
        assertTrue(SettlementState.pending(restored));
        var ledger = new RecipeCommitLedger();
        assertTrue(ledger.load(runtimeTag, restored.getTick(), restored.isFinishPending()));
        assertTrue(ledger.state().outputPaid());
        assertEquals(RecipeCommitLedger.Phase.TERMINAL, ledger.state().phase());
        assertTrue(SettlementState.settle(restored, ledger, () -> calls.incrementAndGet() == 1));
        assertFalse(SettlementState.pending(restored));
        assertEquals(1, calls.get());
        assertEquals(payment.state(), ledger.state());
    }

    @Test void resetKeepsOnlyUnfinishedPaidLanesAndPreservesTheirNativeIdentity() {
        var machine = OWNER.withSuffix("_factory");
        SettlementRules.register(machine, RECIPE, (lane, order, current) -> true);
        assertTrue(SettlementRules.hasRules(machine));
        assertFalse(SettlementRules.hasRules(machine.withSuffix("_other")));
        var saved = new CompoundTag();
        saved.putInt("lane_limit", 6);
        saved.putBoolean("paused", true);
        saved.putInt("lane_count", 6);
        for (int n = 0; n < 6; n++) {
            var lane = new CompoundTag();
            lane.putString("lane_id", n == 1 ? "core-special" : "factory-" + n);
            lane.putBoolean("core", n == 1);
            lane.putString("name", n == 1 ? "special" : "");
            var runtime = new CompoundTag();
            runtime.putBoolean("active", n != 0);
            var ledger = new CompoundTag();
            ledger.putString("phase", n == 2 ? "WAITING_FINISH" : "TERMINAL");
            runtime.put("execution_commit", ledger);
            var recipe = new CompoundTag();
            recipe.putBoolean("finishPending", true);
            recipe.putString("recipeName", n == 4 ? "test:unregistered" : RECIPE.toString());
            var data = new CompoundTag();
            data.putBoolean("mmcr_extra:settlement_pending", n != 3);
            recipe.put("data", data);
            runtime.put("recipe", recipe);
            lane.put("runtime", runtime);
            saved.put("lane_" + n, lane);
        }
        var original = saved.copy();
        var retained = SettlementState.retainedLanes(machine, saved, false);
        assertEquals(original, saved);
        assertNotNull(retained);
        assertEquals(2, retained.getInt("lane_count"));
        assertEquals(6, retained.getInt("lane_limit"));
        assertTrue(retained.getBoolean("paused"));
        assertEquals(saved.getCompound("lane_1"), retained.getCompound("lane_0"));
        assertEquals(saved.getCompound("lane_5"), retained.getCompound("lane_1"));
        assertFalse(retained.contains("lane_2"));
        assertEquals(retained, SettlementState.retainedLanes(machine, retained, false));
        assertNull(SettlementState.retainedLanes(machine.withSuffix("_other"), saved, false));
    }

    @Test void unavailableChunksKeepOnlyLiveUnambiguousPaidJobsAndNeverChangeABlockBreak() {
        var machine = OWNER.withSuffix("_partial");
        SettlementRules.register(machine, RECIPE, (lane, order, current) -> true);
        var saved = new CompoundTag();
        var ledger = new CompoundTag();
        var recipe = new CompoundTag();
        var data = new CompoundTag();
        saved.putBoolean("active", true);
        saved.put("execution_commit", ledger);
        saved.put("recipe", recipe);
        recipe.putString("recipeName", RECIPE.toString());
        recipe.put("data", data);
        for (var phase : RecipeCommitLedger.Phase.values()) {
            ledger.putString("phase", phase.name());
            boolean recoverable = switch (phase) {
                case READY, RESOURCE_PAID, WAITING_FINISH -> true;
                default -> false;
            };
            assertEquals(recoverable, SettlementState.keep(machine, saved, true));
            assertFalse(SettlementState.keep(machine, saved, false));
            assertFalse(SettlementState.keep(OWNER.withSuffix("_unregistered"), saved, true));
        }
        ledger.putString("phase", "READY");
        data.putBoolean("prefetched_energy_reservation", true);
        assertFalse(SettlementState.keep(machine, saved, true));
        data.remove("prefetched_energy_reservation");
        data.put("prefetched_energy_allocations", new net.minecraft.nbt.ListTag());
        assertFalse(SettlementState.keep(machine, saved, true));
        data.remove("prefetched_energy_allocations");
        var lanes = new CompoundTag();
        lanes.putInt("lane_count", 1);
        lanes.put("lane_0", new CompoundTag());
        lanes.getCompound("lane_0").put("runtime", saved);
        assertNotNull(SettlementState.retainedLanes(machine, lanes, true));
        assertNull(SettlementState.retainedLanes(machine, lanes, false));
    }

    @Test void onlyFullySpentPrefetchSurvivesACrossChunkInterruptionAtDelivery() {
        var machine = OWNER.withSuffix("_prefetch");
        SettlementRules.register(machine, RECIPE, (lane, order, current) -> true);
        var order = finishing();
        var saved = new CompoundTag();
        var recipe = new CompoundTag();
        var ledger = new RecipeCommitLedger();
        ledger.settleTick(order.getTick(), true);
        saved.putBoolean("active", true);
        ledger.save(saved);
        order.serialize(recipe, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        saved.put("recipe", recipe);
        var data = new CompoundTag();
        recipe.put("data", data);
        var allocations = new net.minecraft.nbt.ListTag();
        var first = new CompoundTag();
        first.putString("key", "first");
        first.putLong("batch_amount", 1L);
        first.putLong("amount", 0L);
        var second = first.copy();
        second.putString("key", "second");
        allocations.add(first);
        allocations.add(second);
        data.put("prefetched_energy_allocations", allocations);
        var original = saved.copy();
        assertTrue(SettlementState.keep(machine, saved, true));
        assertEquals(original, saved);
        assertFalse(SettlementState.keep(machine, saved, false));
        assertFalse(SettlementState.keep(OWNER, saved, true));
        second.putLong("amount", 1L);
        assertFalse(SettlementState.keep(machine, saved, true));
        second.putInt("amount", 0);
        assertFalse(SettlementState.keep(machine, saved, true));
        second.remove("amount");
        assertFalse(SettlementState.keep(machine, saved, true));
        second.putLong("amount", 0L);
        second.putLong("uncertain_amount", 1L);
        assertFalse(SettlementState.keep(machine, saved, true));
        second.remove("uncertain_amount");
        data.putLong("prefetched_energy_tick_consumed", 1L);
        assertFalse(SettlementState.keep(machine, saved, true));
        data.remove("prefetched_energy_tick_consumed");
        assertTrue(SettlementState.keep(machine, saved, true));
        recipe.putInt("tick", 1);
        assertFalse(SettlementState.keep(machine, saved, true));
        recipe.putInt("tick", order.getTick());
        recipe.putBoolean("finishPending", false);
        assertFalse(SettlementState.keep(machine, saved, true));
        recipe.putBoolean("finishPending", true);
        saved.getCompound("execution_commit").putString("phase", "READY");
        assertFalse(SettlementState.keep(machine, saved, true));
    }

    @Test void uncertainNativeOperationsNeverBecomePaid() {
        var order = finishing();
        var ledger = new RecipeCommitLedger();
        ledger.settleTick(order.getTick(), true);
        ledger.beginNativeExecution();
        ledger.pauseAfterCommitFailure();
        assertFalse(SettlementState.settle(order, ledger, () -> fail("must not settle uncertain native effects")));
        assertFalse(SettlementState.pending(order));
        assertEquals(RecipeCommitLedger.Phase.ERROR_PAUSED, ledger.state().phase());
    }

    @Test void onlyAValidTerminalReceiptMayOutliveItsCatalogEntry() {
        var owner = OWNER.withSuffix("_reload");
        SettlementRules.register(owner, RECIPE, (lane, order, current) -> true);
        var order = finishing();
        var ledger = new RecipeCommitLedger();
        ledger.settleTick(order.getTick(), true);
        ledger.beginNativeExecution();
        ledger.markOutputPaid();
        assertFalse(SettlementState.settle(order, ledger, () -> false));
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var tag = new CompoundTag();
        var saved = new CompoundTag();
        saved.putBoolean("active", true);
        ledger.save(saved);
        order.serialize(tag, registries);
        saved.put("recipe", tag);
        var rejected = new ActiveMachineRecipe.LoadResult(null);
        var recovered = SettlementState.recoverPaid(rejected, owner, saved, registries, OWNER);
        assertTrue(recovered.successful());
        assertTrue(SettlementState.pending(recovered.recipe()));
        assertSame(recovered, SettlementState.recoverPaid(recovered, owner, saved, registries, OWNER));
        assertSame(rejected, SettlementState.recoverPaid(rejected, owner, saved, registries, owner));
        assertSame(rejected, SettlementState.recoverPaid(rejected, owner.withSuffix("_other"), saved, registries, OWNER));
        var tampered = saved.copy();
        tampered.getCompound("recipe").putString("recipe_definition_fingerprint", "invalid");
        assertSame(rejected, SettlementState.recoverPaid(rejected, owner, tampered, registries, OWNER));
        tampered = saved.copy();
        tampered.getCompound("recipe").remove("has_recipe_definition");
        assertSame(rejected, SettlementState.recoverPaid(rejected, owner, tampered, registries, OWNER));
        tampered = saved.copy();
        tampered.getCompound("execution_commit").remove("paid_attempts");
        assertSame(rejected, SettlementState.recoverPaid(rejected, owner, tampered, registries, OWNER));
        tampered = saved.copy();
        tampered.getCompound("execution_commit").putString("phase", "WAITING_FINISH");
        assertSame(rejected, SettlementState.recoverPaid(rejected, owner, tampered, registries, OWNER));
        tampered = saved.copy();
        tampered.getCompound("recipe").getCompound("data").remove("mmcr_extra:settlement_pending");
        assertSame(rejected, SettlementState.recoverPaid(rejected, owner, tampered, registries, OWNER));
        saved.putBoolean("active", false);
        assertSame(rejected, SettlementState.recoverPaid(rejected, owner, saved, registries, OWNER));
    }
}
