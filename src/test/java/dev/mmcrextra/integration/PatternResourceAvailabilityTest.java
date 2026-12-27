package dev.mmcrextra.integration;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.AEKeyTypes;
import appeng.api.stacks.AEKeyTypesInternal;
import appeng.api.stacks.GenericStack;
import appeng.helpers.externalstorage.GenericStackInv;
import cn.howxu.mmcr.api.capability.plan.PlanningReservations;
import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PatternResourceAvailabilityTest {
    private static AEItemKey coal, paper, map;

    @BeforeAll static void bootstrap() {
        net.minecraft.SharedConstants.tryDetectVersion();
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        if (net.neoforged.fml.ModList.get() == null) net.neoforged.fml.ModList.of(List.of(), List.of());
        net.minecraft.server.Bootstrap.bootStrap();
        try {
            AEKeyTypesInternal.getRegistry();
        } catch (IllegalStateException standaloneTest) {
            var registry = new MappedRegistry<AEKeyType>(ResourceKey.createRegistryKey(
                    ResourceLocation.parse("test:availability_key_types")), Lifecycle.stable(), false);
            AEKeyTypesInternal.setRegistry(registry);
            AEKeyTypes.register(AEKeyType.items());
            AEKeyTypes.register(AEKeyType.fluids());
            registry.freeze();
        }
        coal = AEItemKey.of(Items.COAL);
        paper = AEItemKey.of(Items.PAPER);
        map = AEItemKey.of(Items.MAP);
    }

    /** Same identity marker and per-key maximum as HostedPatternDispatcher.Request. */
    private static final class Request extends GenericStackInv implements PlanningReservations.EntrustedInput {
        Request(int size) { super(null, size); }
        @Override public long getMaxAmount(AEKey key) { return Long.MAX_VALUE; }
        @Override public boolean canInsert() { return false; }
    }

    /** Frozen reference for the original allocate(key, Long.MAX_VALUE, plan.copy()) quote. */
    private static long previous(GenericStackInv inventory, AEKey key, PlanningReservations source) {
        var plan = source.copy();
        long remaining = Long.MAX_VALUE;
        for (int i = 0; i < inventory.size() && remaining > 0; ++i) {
            var current = plan.nativeKey(inventory, i, inventory.getKey(i));
            long amount = plan.nativeAmount(inventory, i, inventory.getAmount(i));
            if (!key.equals(current)) continue;
            long n = Math.min(remaining, amount);
            if (n > 0 && plan.reserveNativeExtract(inventory, i, key,
                    inventory.getKey(i), inventory.getAmount(i), n)) remaining -= n;
        }
        return Long.MAX_VALUE - remaining;
    }

    @Test void noTrialCopiesNoInventoryMutationAndOnlyRealReservationMarksEntrustedInput() {
        var inventory = new Request(3);
        inventory.setStack(0, new GenericStack(coal, 5));
        inventory.setStack(1, new GenericStack(paper, 7));
        inventory.setStack(2, new GenericStack(coal, 4));
        var cap = new PatternResourceCapability(inventory, "unused");
        var plan = new PlanningReservations();
        var counter = new PlanningReservations.StateKey<Object>() {
            int copies;
            @Override public Object create() { return new Object(); }
            @Override public Object copy(Object value) { copies++; return new Object(); }
        };
        plan.state(counter);
        assertEquals(9, previous(inventory, coal, plan));
        assertEquals(1, counter.copies);
        for (int i = 0; i < 10; i++) assertEquals(9, cap.available(coal, plan));
        assertEquals(1, counter.copies);
        assertFalse(plan.debitsEntrustedInput());
        assertTrue(plan.reserveNativeExtract(inventory, 0, coal, coal, 5, 2));
        assertTrue(plan.debitsEntrustedInput());
        assertEquals(7, cap.available(coal, plan));
        assertEquals(7, cap.available(paper, plan));
        assertEquals(5, inventory.getAmount(0));
        assertEquals(3, plan.nativeAmount(inventory, 0, 5));
        assertTrue(plan.debitsEntrustedInput());
    }

    @Test void honorsVirtualKeyAndAmountAndKeepsIndependentInventoryIdentity() {
        var a = new Request(2);
        var b = new Request(2);
        a.setStack(0, new GenericStack(coal, 6));
        b.setStack(0, new GenericStack(coal, 6));
        var first = new PatternResourceCapability(a, "unused");
        var second = new PatternResourceCapability(b, "unused");
        var plan = new PlanningReservations();
        assertTrue(plan.reserveNativeExtract(a, 0, coal, coal, 6, 6));
        assertTrue(plan.reserveNativeInsert(a, 0, paper, coal, 6, 20, 9));
        assertTrue(plan.reserveNativeInsert(a, 1, paper, null, 0, 20, 2));
        assertEquals(0, first.available(coal, plan));
        assertEquals(11, first.available(paper, plan));
        assertEquals(6, second.available(coal, plan));
        assertEquals(0, second.available(paper, plan));
        assertEquals(6, first.available(coal, new PlanningReservations()));
        assertEquals(0, first.available(ResourceLocation.parse("test:unknown"), false, plan));
        assertEquals(0, first.available(ResourceLocation.parse("test:unknown"), true, plan));
    }

    @Test void totalsSaturateAndOrdinaryInventoriesStayUnmarked() {
        var inventory = new Request(2);
        inventory.setStack(0, new GenericStack(coal, Long.MAX_VALUE - 2));
        inventory.setStack(1, new GenericStack(coal, 4));
        var cap = new PatternResourceCapability(inventory, "unused");
        var plan = new PlanningReservations();
        assertEquals(Long.MAX_VALUE, cap.available(coal, plan));
        assertEquals(previous(inventory, coal, plan), cap.available(coal, plan));
        var ordinary = new GenericStackInv(null, 1);
        ordinary.setStack(0, new GenericStack(coal, 4));
        assertTrue(plan.reserveNativeExtract(ordinary, 0, coal, coal, 4, 1));
        assertFalse(plan.debitsEntrustedInput());
        assertEquals(3, new PatternResourceCapability(ordinary, "unused").available(coal, plan));
        assertFalse(plan.debitsEntrustedInput());
    }

    @Test void seededDifferentialAgainstOriginalQuote() {
        var random = new Random(0x9b20979adL);
        var keys = List.of(coal, paper, map);
        for (int turn = 0; turn < 1024; ++turn) {
            var inventory = new Request(1 + random.nextInt(16));
            var cap = new PatternResourceCapability(inventory, "unused");
            var plan = new PlanningReservations();
            for (int slot = 0; slot < inventory.size(); slot++) {
                var key = keys.get(random.nextInt(keys.size()));
                int amount = random.nextInt(128);
                if (amount > 0) inventory.setStack(slot, new GenericStack(key, amount));
                int take = random.nextBoolean() ? amount : random.nextInt(amount + 1);
                if (take > 0) assertTrue(plan.reserveNativeExtract(inventory, slot, key, key, amount, take));
                if (random.nextBoolean()) {
                    var insert = take == amount ? keys.get(random.nextInt(keys.size())) : key;
                    assertTrue(plan.reserveNativeInsert(inventory, slot, insert, inventory.getKey(slot),
                            amount, Long.MAX_VALUE, 1 + random.nextInt(256)));
                }
            }
            boolean entrusted = plan.debitsEntrustedInput();
            for (var key : keys) {
                assertEquals(previous(inventory, key, plan), cap.available(key, plan), "case " + turn);
                assertEquals(entrusted, plan.debitsEntrustedInput());
            }
        }
    }
}
