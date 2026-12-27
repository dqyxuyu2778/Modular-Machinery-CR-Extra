package dev.mmcrextra.pattern;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.ids.AEComponents;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.externalstorage.GenericStackInv;
import cn.howxu.mmcr.api.recipe.RecipeRegistry;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.adapter.AE2NativeAdapters;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.HostedPatternInventory;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Server-thread FIFO. An accepted CPU delivery belongs to exactly one queue or native inventory. */
public final class BufferedPatternQueue {
    public static final int LIMIT = 64, KEY_LIMIT = 256;
    public static final String SAVE = "mmcr_extra_buffer";
    private static final int RETRY_TICKS = 20, HANDOFF_BUDGET = 4;
    // Retained through this tick's post event only. Re-entrant scheduling is deferred to the next batch.
    private static final ArrayDeque<PatternInterfaceBlockEntity> READY = new ArrayDeque<>();
    private static int recipeGeneration;

    private record Request(AEItemKey pattern, KeyCounter[] inputs) {}
    private record Portion(int slot, AEKey key, long amount) {}
    private final ArrayDeque<Request> requests = new ArrayDeque<>();
    private boolean scheduled, replaying, refunding, decodeBlocked;
    private KeyCounter[] handingOff;
    private Tag opaque;
    private int seenGeneration;
    private long seenCatalog;
    private long retryAt = Long.MIN_VALUE;
    private long revision = Long.MIN_VALUE;
    private long hostedRevision = Long.MIN_VALUE;
    private int hosted, retired;

    public static void reloaded() { recipeGeneration++; }

    public static void clearScheduled() {
        while (!READY.isEmpty()) queue(READY.removeFirst()).scheduled = false;
    }

    private static BufferedPatternQueue queue(PatternInterfaceBlockEntity host) {
        return ((BufferedHost)(Object)host).extraQueue();
    }

    public void wake() {
        retryAt = Long.MIN_VALUE;
        decodeBlocked = false;
    }

    /** In 0.2.6 retire(), eligibility() and refund() notify listeners without incrementing revision(). */
    public void hostedChanged() {
        hostedRevision = Long.MIN_VALUE;
        if (!replaying && !decodeBlocked && !refunding) wake();
    }

    private void refreshHosted(HostedPatternInventory inventory) {
        if (hostedRevision == inventory.revision()) return;
        hosted = retired = 0;
        if (!inventory.isEmpty()) {
            for (var group : inventory.groups()) {
                if (group.gate() == HostedPatternInventory.Gate.REFUND) retired++;
                else hosted++;
            }
        }
        hostedRevision = inventory.revision();
    }

    int hostedCount(HostedPatternInventory inventory) { refreshHosted(inventory); return hosted; }
    int retiredCount(HostedPatternInventory inventory) { refreshHosted(inventory); return retired; }

    public static void schedule(PatternInterfaceBlockEntity host) {
        if (!(host.getLevel() instanceof ServerLevel level) || host.isRemoved()) return;
        var queue = queue(host);
        if (queue.scheduled || queue.requests.isEmpty() || queue.opaque != null || queue.replaying
                || !host.hostedOnline()) return;
        if (queue.coolingDown(level.getGameTime()) && (queue.refunding || queue.decodeBlocked
                || queue.revision == readiness(host, level))) return;
        queue.scheduled = true;
        READY.addLast(host);
    }

    boolean coolingDown(long now) {
        return retryAt > now && seenGeneration == recipeGeneration && seenCatalog == RecipeRegistry.registryVersion();
    }

    void beginAttempt(long now) {
        seenGeneration = recipeGeneration;
        seenCatalog = RecipeRegistry.registryVersion();
        retryAt = now + RETRY_TICKS;
        decodeBlocked = false;
    }

    // Only a wake hint. The actual pattern, pool, sensor and reservation are rechecked on every handoff.
    private static long readiness(PatternInterfaceBlockEntity host, ServerLevel level) {
        long hash = host.hostedPatterns().revision();
        for (var position : host.linkedControllerPositions()) {
            if (!level.hasChunkAt(position)
                    || !(level.getBlockEntity(position) instanceof MachineControllerBlockEntity controller)) continue;
            var components = controller.componentRuntime();
            hash = hash * 31L + position.asLong();
            hash = hash * 31L + controller.lifecycleEpoch();
            hash = hash * 31L + controller.currentStructureVersion();
            hash = hash * 31L + controller.resourceAvailabilityEpoch();
            hash = hash * 31L + components.capabilityVersion();
            hash = hash * 31L + components.modifierVersion();
            hash = hash * 31L + components.stateVersion();
        }
        return hash;
    }

    public static void afterServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        for (int n = READY.size(); n > 0 && !READY.isEmpty(); n--) {
            var host = READY.removeFirst();
            var queue = queue(host);
            queue.scheduled = false;
            if (host.getLevel() instanceof ServerLevel world && world.getServer() == event.getServer()
                    && !host.isRemoved() && world.hasChunkAt(host.getBlockPos())
                    && world.getBlockEntity(host.getBlockPos()) == host) queue.tick(host);
        }
    }

    public int size() { return requests.size() + (opaque == null ? 0 : 1); }
    public boolean replaying() { return replaying; }
    public boolean isHandoff(KeyCounter[] inputs) { return handingOff != null && inputs == handingOff; }
    public boolean refunding() { return refunding; }
    public boolean unreadable() { return opaque != null; }

    public boolean hasRoom() {
        return !replaying && !refunding && opaque == null && requests.size() < LIMIT;
    }

    public boolean open(HostedPatternInventory inventory) {
        return hasRoom() && retiredCount(inventory) == 0;
    }

    public boolean canOffer(PatternInterfaceBlockEntity host) {
        return open(host.hostedPatterns()) && host.acceptingHostedInputs();
    }

    @Nullable private static IPatternDetails decode(AEItemKey key, Level level) {
        try {
            return PatternDetailsHelper.decodePattern(key, level);
        } catch (RuntimeException unsupported) {
            // Add-on codecs can be absent after reload. Preserve the original order for a local refund.
            return null;
        }
    }

    public boolean offer(PatternInterfaceBlockEntity host, IPatternDetails pattern, KeyCounter[] inputs) {
        if (inputs == null || inputs.length == 0 || inputs.length > KEY_LIMIT || !canOffer(host)) return false;
        var key = pattern.getDefinition();
        var decoded = decode(key, host.getLevel());
        if (decoded == null || !decoded.getOutputs().equals(pattern.getOutputs())
                || decoded.getInputs().length != inputs.length || !enqueue(key, inputs)) return false;
        try {
            host.setChanged();
        } catch (RuntimeException failure) {
            // Returning false after the counters were consumed would let the CPU submit them twice.
            com.mojang.logging.LogUtils.getLogger().error("Buffered pattern accepted at {}, notification failed",
                    host.getBlockPos(), failure);
        }
        return true;
    }

    /** No owner changes until the whole batch can be persisted and all counters have been copied. */
    boolean enqueue(AEItemKey pattern, KeyCounter[] inputs) {
        if (!hasRoom() || inputs.length == 0 || inputs.length > KEY_LIMIT) return false;
        int keys = 0;
        // AE2 supplies mutable counters. Equal contents in distinct slots are valid, but copying
        // one non-empty holder twice would create two refunds from a single delivery.
        var seen = inputs.length > 1 ? new IdentityHashMap<KeyCounter, Boolean>(inputs.length) : null;
        var copy = new KeyCounter[inputs.length];
        for (int i = 0; i < inputs.length; i++) {
            if (inputs[i] == null || (seen != null && !inputs[i].isEmpty()
                    && seen.put(inputs[i], Boolean.TRUE) != null)) return false;
            copy[i] = new KeyCounter();
            for (var entry : inputs[i]) {
                if (entry.getLongValue() <= 0 || ++keys > KEY_LIMIT) return false;
                copy[i].add(entry.getKey(), entry.getLongValue());
            }
        }
        if (keys == 0) return false;
        if (requests.isEmpty()) wake();
        requests.addLast(new Request(pattern, copy));
        for (var holder : inputs) holder.clear();
        return true;
    }

    boolean beginRefund() {
        if (replaying || requests.isEmpty() || refunding) return false;
        refunding = true;
        wake();
        return true;
    }

    /** The button targets this II port only. Mirrors and other controllers keep their own orders. */
    public void requestRefund(PatternInterfaceBlockEntity host) {
        if (replaying || !(host.getLevel() instanceof ServerLevel) || host.isRemoved()) return;
        if (beginRefund()) host.setChanged();
        if (!host.hostedPatterns().isEmpty()) {
            host.markLocalHostedRefund();
            host.tryLocalHostedRefund();
        }
        schedule(host);
    }

    public void tick(PatternInterfaceBlockEntity host) {
        if (!(host.getLevel() instanceof ServerLevel level) || host.isRemoved() || replaying || opaque != null
                || requests.isEmpty() || !host.hostedOnline()) return;
        replaying = true;
        beginAttempt(level.getGameTime());
        try {
            for (int i = 0; i < HANDOFF_BUDGET && !requests.isEmpty() && host.hostedOnline(); i++) {
                var request = requests.getFirst();
                if (refunding) {
                    var returns = host.getLogic().getReturnInv();
                    if (!refundHead(returns, IActionSource.ofMachine(host))) break;
                    host.setChanged();
                    returns.onChange();
                    host.saveChanges();
                    if (requests.peekFirst() == request) break;
                } else {
                    if (!host.hostedPatterns().canAccept(request.pattern)) break;
                    var pattern = decode(request.pattern, level);
                    if (pattern == null || !request.pattern.equals(pattern.getDefinition())) {
                        decodeBlocked = true;
                        break;
                    }
                    if (!handoff(host.craftingMachine(), pattern)) break;
                    host.setChanged();
                }
                if (i + 1 == HANDOFF_BUDGET) wake();
            }
        } finally {
            replaying = false;
            if (requests.isEmpty()) refunding = false;
            else if (!refunding && !decodeBlocked && retryAt > level.getGameTime()) revision = readiness(host, level);
        }
    }

    boolean handoff(ICraftingMachine target, IPatternDetails pattern) {
        var request = requests.getFirst();
        if (handingOff != null || refunding || !request.pattern.equals(pattern.getDefinition())) return false;
        handingOff = request.inputs;
        try {
            if (!target.pushPattern(pattern, request.inputs, Direction.UP) && !empty(request)) return false;
            requests.removeFirst();
            return true;
        } finally {
            handingOff = null;
        }
    }

    private static boolean empty(Request request) {
        for (var slot : request.inputs) for (var entry : slot) if (entry.getLongValue() > 0) return false;
        return true;
    }

    /** Plan cumulative returns against the native slot limits. Publish ownership before any listener. */
    boolean refundHead(GenericStackInv returns, IActionSource source) {
        if (!refunding || requests.isEmpty() || !returns.canInsert()) return false;
        var request = requests.getFirst();
        var projected = AE2NativeAdapters.copyForSimulation(returns);
        // MMCR can load balances above today's aggregate or slot limits. Its simulation copy
        // clamps them through setStack. Wait for AE2 to drain that inventory instead of publishing
        // a truncated snapshot, even when the stack being refunded is an unrelated key.
        for (int slot = 0; slot < returns.size(); slot++) {
            if (!Objects.equals(returns.getStack(slot), projected.getStack(slot))) return false;
        }
        ArrayList<Portion> moved = null;
        for (int i = 0; i < request.inputs.length; i++) {
            for (var entry : request.inputs[i]) {
                if (entry.getLongValue() <= 0) continue;
                long amount = projected.insert(entry.getKey(), entry.getLongValue(), Actionable.MODULATE, source);
                if (amount <= 0) continue;
                if (moved == null) moved = new ArrayList<>();
                moved.add(new Portion(i, entry.getKey(), amount));
            }
        }
        if (moved == null || !returns.canInsert()) return false;
        returns.beginBatch();
        try {
            for (int slot = 0; slot < returns.size(); slot++) {
                var next = projected.getStack(slot);
                if (!Objects.equals(returns.getStack(slot), next)) returns.setStack(slot, next);
            }
            for (var part : moved) request.inputs[part.slot].remove(part.key, part.amount);
            if (empty(request)) requests.removeFirst();
            if (requests.isEmpty()) refunding = false;
        } finally {
            returns.endBatchSuppressed();
        }
        return true;
    }

    public void write(CompoundTag target, HolderLookup.Provider registries) {
        if (opaque != null) {
            target.put(SAVE, opaque.copy());
            return;
        }
        if (requests.isEmpty()) {
            target.remove(SAVE);
            return;
        }
        var root = new CompoundTag();
        root.putInt("version", 1);
        root.putBoolean("refund", refunding);
        var orders = new ListTag();
        for (var request : requests) {
            // A nested native listener may save after clearing counters but before returning to handoff().
            if (request.inputs == handingOff && empty(request)) continue;
            var tag = new CompoundTag();
            tag.put("pattern", GenericStack.writeTag(registries, new GenericStack(request.pattern, 1)));
            var slots = new ListTag();
            for (var holder : request.inputs) {
                var entries = new ListTag();
                for (var entry : holder) {
                    if (entry.getLongValue() > 0) entries.add(GenericStack.writeTag(registries,
                            new GenericStack(entry.getKey(), entry.getLongValue())));
                }
                slots.add(entries);
            }
            tag.put("inputs", slots);
            orders.add(tag);
        }
        root.put("orders", orders);
        target.put(SAVE, root);
    }

    public void read(CompoundTag source, HolderLookup.Provider registries) {
        wake();
        hostedRevision = Long.MIN_VALUE;
        requests.clear();
        opaque = null;
        refunding = false;
        var raw = source.get(SAVE);
        if (raw == null) return;
        // Preserve an undecodable inventory byte-for-byte. No prefix may be dispatched on its own.
        if (!(raw instanceof CompoundTag root) || !restore(root, registries)) {
            requests.clear();
            opaque = raw.copy();
        }
    }

    // AE2 19.2 can wrap a failed key decoder in a missing-content item instead of returning null.
    // Never hand that placeholder to the ME network in place of the original material.
    private static boolean unresolved(AEKey key) {
        return key instanceof AEItemKey item && item.hasComponents()
                && item.get(AEComponents.MISSING_CONTENT_AEKEY_DATA) != null;
    }

    private boolean restore(CompoundTag root, HolderLookup.Provider registries) {
        if (root.getInt("version") != 1 || !(root.get("orders") instanceof ListTag orders)
                || orders.size() > LIMIT || !orders.isEmpty() && orders.getElementType() != Tag.TAG_COMPOUND) return false;
        try {
            for (var raw : orders) {
                var tag = (CompoundTag)raw;
                var def = GenericStack.readTag(registries, tag.getCompound("pattern"));
                if (def == null || def.amount() != 1 || !(def.what() instanceof AEItemKey key) || unresolved(key)
                        || !(tag.get("inputs") instanceof ListTag slots) || slots.isEmpty()
                        || slots.size() > KEY_LIMIT || slots.getElementType() != Tag.TAG_LIST) return false;
                var holders = new KeyCounter[slots.size()];
                int keys = 0;
                for (int i = 0; i < holders.length; i++) {
                    holders[i] = new KeyCounter();
                    for (var entry : (ListTag)slots.get(i)) {
                        if (!(entry instanceof CompoundTag compound)) return false;
                        var stack = GenericStack.readTag(registries, compound);
                        if (stack == null || stack.amount() <= 0 || unresolved(stack.what()) || ++keys > KEY_LIMIT
                                || holders[i].get(stack.what()) != 0) return false;
                        holders[i].add(stack.what(), stack.amount());
                    }
                }
                if (keys != 0) requests.addLast(new Request(key, holders));
            }
            refunding = !requests.isEmpty() && root.getBoolean("refund");
            return true;
        } catch (RuntimeException missingKeyType) {
            return false;
        }
    }
}
