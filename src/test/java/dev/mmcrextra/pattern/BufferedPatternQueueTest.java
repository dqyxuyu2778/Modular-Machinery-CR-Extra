package dev.mmcrextra.pattern;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.AEKeyTypes;
import appeng.api.stacks.AEKeyTypesInternal;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.helpers.externalstorage.GenericStackInv;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.HostedPatternInventory;
import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BufferedPatternQueueTest {
    private static RegistryAccess access;
    private static AEItemKey coal, paper, other;

    private static java.lang.reflect.Field binding;

    @org.junit.jupiter.api.AfterAll static void releaseFixture() throws Exception {
        if (binding != null) binding.set(appeng.core.definitions.AEItems.MISSING_CONTENT.holder(), null);
    }

    @BeforeAll static void bootstrap() throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        if (net.neoforged.fml.ModList.get() == null) net.neoforged.fml.ModList.of(List.of(), List.of());
        net.minecraft.server.Bootstrap.bootStrap();
        try {
            AEKeyTypesInternal.getRegistry();
        } catch (IllegalStateException standaloneTest) {
            var registry = new MappedRegistry<AEKeyType>(ResourceKey.createRegistryKey(
                    ResourceLocation.parse("test:buffered_key_types")), Lifecycle.stable(), false);
            AEKeyTypesInternal.setRegistry(registry);
            AEKeyTypes.register(AEKeyType.items());
            AEKeyTypes.register(AEKeyType.fluids());
            registry.freeze();
        }
        // AE2's item codec checks its missing-content sentinel on every encode. In this
        // standalone worker no registration event binds the holder. Avoid mutating vanilla registries.
        var missing = appeng.core.definitions.AEItems.MISSING_CONTENT.holder();
        if (!missing.isBound()) {
            binding = net.neoforged.neoforge.registries.DeferredHolder.class.getDeclaredField("holder");
            binding.setAccessible(true);
            binding.set(missing, net.minecraft.core.Holder.direct(Items.BARRIER));
        }
        access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        paper = AEItemKey.of(Items.PAPER);
        other = AEItemKey.of(Items.MAP);
        coal = AEItemKey.of(Items.COAL);
    }

    private static KeyCounter[] inputs(long count) {
        var slot = new KeyCounter();
        slot.add(coal, count);
        return new KeyCounter[]{slot};
    }

    private record Pattern(AEItemKey key) implements IPatternDetails {
        @Override public AEItemKey getDefinition() { return key; }
        @Override public List<GenericStack> getOutputs() { return List.of(new GenericStack(coal, 1)); }
        @Override public IInput[] getInputs() { return new IInput[1]; }
    }

    private interface Transfer extends ICraftingMachine {
        default PatternContainerGroup getCraftingMachineInfo() { return PatternContainerGroup.nothing(); }
        default boolean acceptsPlans() { return true; }
    }

    private static CompoundTag saved(BufferedPatternQueue queue) {
        var tag = new CompoundTag();
        queue.write(tag, access);
        return tag;
    }

    private static BufferedPatternQueue restart(BufferedPatternQueue queue) {
        var loaded = new BufferedPatternQueue();
        loaded.read(saved(queue), access);
        return loaded;
    }

    @Test void refundGateFollowsNotificationsEvenWhenTheUpstreamRevisionDoesNotChange() {
        var queue = new BufferedPatternQueue();
        var nativeQueue = new HostedPatternInventory(queue::hostedChanged);
        assertTrue(nativeQueue.accept(new Pattern(paper), inputs(7), 40, Actionable.MODULATE));
        long revision = nativeQueue.revision();
        assertTrue(queue.open(nativeQueue));
        assertEquals(1, queue.hostedCount(nativeQueue));
        nativeQueue.retireAll();
        assertEquals(revision, nativeQueue.revision());
        assertFalse(queue.open(nativeQueue));
        assertEquals(1, queue.retiredCount(nativeQueue));
        var returned = new AtomicInteger();
        MEStorage storage = new MEStorage() {
            public long insert(AEKey key, long amount, Actionable mode, IActionSource source) {
                int accepted = (int)Math.min(4, amount);
                returned.addAndGet(accepted);
                return accepted;
            }
            public Component getDescription() { return Component.empty(); }
        };
        nativeQueue.refund(storage, IActionSource.empty(), false);
        assertEquals(4, returned.get());
        assertFalse(queue.open(nativeQueue));
        nativeQueue.refund(storage, IActionSource.empty(), false);
        assertEquals(7, returned.get());
        assertEquals(revision, nativeQueue.revision());
        assertTrue(queue.open(nativeQueue));
        assertEquals(0, queue.retiredCount(nativeQueue));
        assertEquals(0, queue.hostedCount(nativeQueue));
    }

    @Test void busyAndSensorChangesPreserveFifoAcrossRestartAndDoNotRepay() {
        var initial = new BufferedPatternQueue();
        long bulk = 1L << 36;
        var counters = inputs(bulk);
        assertTrue(initial.enqueue(paper, counters));
        assertTrue(counters[0].isEmpty());
        assertTrue(initial.enqueue(other, inputs(2)));
        var queue = restart(initial);
        assertEquals(2, queue.size());
        var allowed = new AtomicBoolean();
        var nativeQueue = new HostedPatternInventory(() -> {
            // Upstream clears input counters before notifying listeners. Saving here must not duplicate them.
            assertEquals(1, restart(queue).size());
        });
        Transfer replay = (details, slots, direction) -> {
            assertSame(Direction.UP, direction);
            assertTrue(queue.isHandoff(slots));
            assertFalse(queue.isHandoff(inputs(1)));
            return allowed.get() && nativeQueue.accept(details, slots, 40, Actionable.MODULATE);
        };
        assertFalse(queue.handoff(replay, new Pattern(other)));
        assertFalse(queue.handoff(replay, new Pattern(paper)));
        assertEquals(saved(initial), saved(queue));
        allowed.set(true);
        assertTrue(queue.handoff(replay, new Pattern(paper)));
        assertEquals(bulk, nativeQueue.group(paper).materials().get(coal));
        assertEquals(1, queue.size());
        assertFalse(queue.handoff(replay, new Pattern(paper)));
        assertEquals(bulk, nativeQueue.group(paper).materials().get(coal));
        var reloaded = restart(queue);
        assertTrue(reloaded.handoff((Transfer)(details, slots, direction) -> {
            assertEquals(2, slots[0].get(coal));
            slots[0].clear();
            return false;
        }, new Pattern(other)));
        assertEquals(0, reloaded.size());
    }

    @Test void capacityAndInvalidBatchesNeverTouchTheCallersCounters() {
        var queue = new BufferedPatternQueue();
        var invalid = inputs(5);
        assertFalse(queue.enqueue(paper, new KeyCounter[]{invalid[0], null}));
        assertEquals(5L, invalid[0].get(coal));
        assertFalse(queue.enqueue(paper, new KeyCounter[BufferedPatternQueue.KEY_LIMIT + 1]));
        assertFalse(queue.enqueue(paper, new KeyCounter[]{new KeyCounter()}));
        for (int i = 0; i < BufferedPatternQueue.LIMIT; i++) assertTrue(queue.enqueue(paper, inputs(i + 1)));
        assertFalse(queue.enqueue(paper, invalid));
        assertEquals(5L, invalid[0].get(coal));
        assertEquals(BufferedPatternQueue.LIMIT, restart(queue).size());
    }

    @Test void partialRefundResumesOnlyTheRemainderAndRejectsNewOrders() {
        var queue = new BufferedPatternQueue();
        assertTrue(queue.enqueue(paper, new KeyCounter[]{inputs(3)[0], inputs(7)[0]}));
        assertTrue(queue.beginRefund());
        assertFalse(queue.beginRefund());
        assertFalse(queue.enqueue(paper, inputs(1)));
        var changes = new AtomicInteger();
        var returns = new GenericStackInv(changes::incrementAndGet, 1);
        returns.setCapacity(AEKeyType.items(), 6);
        var source = IActionSource.empty();
        assertTrue(queue.refundHead(returns, source));
        assertEquals(6, returns.getAmount(0));
        assertEquals(0, changes.get());
        returns.onChange();
        assertEquals(1, changes.get());
        var partial = restart(queue);
        assertTrue(partial.refunding());
        assertFalse(partial.refundHead(returns, source));
        assertEquals(saved(queue), saved(partial));
        returns.clear();
        assertTrue(partial.refundHead(returns, source));
        assertEquals(4, returns.getAmount(0));
        assertEquals(0, partial.size());
        assertFalse(partial.refunding());
        assertFalse(partial.refundHead(returns, source));
        assertTrue(partial.hasRoom());
    }

    @Test void temporarilyClosedReturnInventoryDoesNotConsumeTheRequest() {
        var queue = new BufferedPatternQueue();
        queue.enqueue(paper, inputs(7));
        queue.beginRefund();
        var snapshot = saved(queue);
        var returns = new GenericStackInv(null, 1) {
            @Override public boolean canInsert() { return false; }
        };
        assertFalse(queue.refundHead(returns, IActionSource.empty()));
        assertTrue(returns.isEmpty());
        assertEquals(snapshot, saved(queue));
    }

    @Test void damagedLaterOrderDoesNotExposeOrLoseTheValidPrefix() {
        var queue = new BufferedPatternQueue();
        queue.enqueue(paper, inputs(3));
        queue.enqueue(other, inputs(2));
        var raw = saved(queue);
        raw.getCompound(BufferedPatternQueue.SAVE).getList("orders", Tag.TAG_COMPOUND)
                .getCompound(1).remove("inputs");
        var loaded = new BufferedPatternQueue();
        loaded.read(raw, access);
        assertTrue(loaded.unreadable());
        assertFalse(loaded.hasRoom());
        assertFalse(loaded.beginRefund());
        assertEquals(raw, saved(loaded));
        raw.putString(BufferedPatternQueue.SAVE, "future format");
        loaded.read(raw, access);
        assertEquals(raw, saved(loaded));
    }

    @Test void missingAddonKeyIsRetainedInsteadOfRefundingASubstitute() {
        var queue = new BufferedPatternQueue();
        queue.enqueue(paper, inputs(5));
        var raw = saved(queue);
        var slots = raw.getCompound(BufferedPatternQueue.SAVE).getList("orders", Tag.TAG_COMPOUND)
                .getCompound(0).getList("inputs", Tag.TAG_LIST);
        var entry = ((net.minecraft.nbt.ListTag)slots.get(0)).getCompound(0);
        assertTrue(entry.contains("#t"));
        entry.putString("#t", "absent:removed_key_type");
        var loaded = new BufferedPatternQueue();
        loaded.read(raw, access);
        assertTrue(loaded.unreadable());
        assertFalse(loaded.hasRoom());
        assertFalse(loaded.beginRefund());
        assertEquals(raw, saved(loaded));
    }

    @Test void blockedAttemptsRetainCooldownUntilWakeReloadOrExpiry() {
        var queue = new BufferedPatternQueue();
        queue.beginAttempt(100);
        assertTrue(queue.coolingDown(119));
        assertFalse(queue.coolingDown(120));
        queue.beginAttempt(200);
        BufferedPatternQueue.reloaded();
        assertFalse(queue.coolingDown(201));
        queue.beginAttempt(300);
        queue.wake();
        assertFalse(queue.coolingDown(301));
        queue.beginAttempt(400);
        queue.hostedChanged();
        assertFalse(queue.coolingDown(401));
    }

    @Test void aRepeatedNonEmptyHolderIsRejectedBeforeEitherCounterIsConsumed() {
        var queue = new BufferedPatternQueue();
        var first = inputs(7)[0];
        var last = inputs(7)[0];
        var repeated = new KeyCounter[BufferedPatternQueue.KEY_LIMIT];
        for (int i = 0; i < repeated.length; i++) repeated[i] = new KeyCounter();
        repeated[0] = first;
        repeated[1] = last;
        repeated[repeated.length - 1] = first;
        assertFalse(queue.enqueue(paper, repeated));
        assertEquals(0, queue.size());
        assertEquals(7, first.get(coal));
        assertEquals(7, last.get(coal));
        // Two distinct counters holding the same item are legitimate. Shared empty slots are harmless.
        var empty = new KeyCounter();
        assertTrue(queue.enqueue(paper, new KeyCounter[]{first, empty, last, empty}));
        assertTrue(first.isEmpty());
        assertTrue(last.isEmpty());
        var saved = restart(queue);
        assertTrue(saved.beginRefund());
        var returns = new GenericStackInv(null, 1);
        returns.setCapacity(AEKeyType.items(), 64);
        assertTrue(saved.refundHead(returns, IActionSource.empty()));
        assertEquals(14, returns.getAmount(0));
        assertEquals(0, saved.size());
    }

    @Test void drainingTheQueueClearsOnlyItsOwnKeyOnAReusedSaveTarget() {
        var queue = new BufferedPatternQueue();
        assertTrue(queue.enqueue(paper, inputs(5)));
        var tag = saved(queue);
        tag.putString("unrelated", "keep");
        assertTrue(queue.beginRefund());
        var returns = new GenericStackInv(null, 1);
        returns.setCapacity(AEKeyType.items(), 64);
        assertTrue(queue.refundHead(returns, IActionSource.empty()));
        queue.write(tag, access);
        assertFalse(tag.contains(BufferedPatternQueue.SAVE));
        assertEquals("keep", tag.getString("unrelated"));
        var loaded = new BufferedPatternQueue();
        loaded.read(tag, access);
        assertEquals(0, loaded.size());
        assertFalse(loaded.beginRefund());
        assertEquals(5, returns.getAmount(0));
    }

    @Test void differingSimulationBaselineNeitherPublishesNorSkipsTheFifoHead() {
        // Standalone JUnit has no MMCR GenericStackInvAccessor. Emulate a native return slot
        // whose simulation read was clamped to one despite an actual balance of eleven.
        class LegacyReturns extends GenericStackInv {
            boolean clamp;
            LegacyReturns() { super(null, 2); }
            @Override public GenericStack getStack(int slot) {
                if (slot == 0 && clamp) {
                    clamp = false;
                    return new GenericStack(other, 1);
                }
                return super.getStack(slot);
            }
        }
        var returns = new LegacyReturns();
        returns.setCapacity(AEKeyType.items(), 64);
        returns.setStack(0, new GenericStack(other, 11));
        returns.clamp = true;
        var queue = new BufferedPatternQueue();
        assertTrue(queue.enqueue(paper, inputs(5)));
        assertTrue(queue.enqueue(other, inputs(2)));
        assertTrue(queue.beginRefund());
        var before = saved(queue);
        assertFalse(queue.refundHead(returns, IActionSource.empty()));
        assertEquals(before, saved(queue));
        assertEquals(11, returns.getAmount(0));
        assertNull(returns.getStack(1));
        var restored = restart(queue);
        assertTrue(restored.refunding());
        assertTrue(restored.refundHead(returns, IActionSource.empty()));
        assertEquals(5, returns.getAmount(1));
        assertEquals(1, restored.size());
        assertTrue(restored.refundHead(returns, IActionSource.empty()));
        assertEquals(7, returns.getAmount(1));
        assertEquals(11, returns.getAmount(0));
        assertEquals(0, restored.size());
        assertFalse(restored.refundHead(returns, IActionSource.empty()));
    }
}
