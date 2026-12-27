package dev.mmcrextra.processing;

import cn.howxu.mmcr.api.recipe.ActiveMachineRecipe;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.runtime.FactoryRuntime;
import cn.howxu.mmcr.internal.runtime.RecipeCommitLedger;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import dev.mmcrextra.api.factory.FactoryRules;
import dev.mmcrextra.api.processing.SettlementHook;
import dev.mmcrextra.api.processing.SettlementRules;
import java.util.function.BooleanSupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** The native TERMINAL ledger remains authoritative. This marker only extends order retention. */
public final class SettlementState {
    private static final String PENDING = "mmcr_extra:settlement_pending";

    private SettlementState() {}

    @Nullable public static SettlementHook hook(MachineControllerBlockEntity machine, @Nullable ActiveMachineRecipe order) {
        return order == null || order.getRecipe() == null ? null : SettlementRules.find(machine, order.getRecipe());
    }

    static boolean pending(@Nullable ActiveMachineRecipe order) {
        return order != null && order.isFinishPending() && order.getDataCompound().getBoolean(PENDING);
    }

    public static boolean retain(MachineControllerBlockEntity machine, @Nullable ActiveMachineRecipe order) {
        return pending(order) && hook(machine, order) != null;
    }

    private static boolean outstanding(CraftingRuntime lane) {
        return lane.ledger().state().outputPaid() && retain(lane.controller(), lane.activeRecipe());
    }

    // MMCR already has a deferred native restore path. Filter its snapshots, never reconstruct orders.
    static boolean outstanding(ResourceLocation machine, @Nullable CompoundTag saved) {
        if (saved == null || !saved.getBoolean("active")
                || !"TERMINAL".equals(saved.getCompound("execution_commit").getString("phase"))) return false;
        var recipe = saved.getCompound("recipe");
        return recipe.getBoolean("finishPending") && recipe.getCompound("data").getBoolean(PENDING)
                && SettlementRules.find(machine, ResourceLocation.tryParse(recipe.getString("recipeName"))) != null;
    }

    /**
     * A controller can lose part of the build while its own chunk keeps ticking. Only retain
     * this mod's registered jobs. MMCR will still check the live catalog, ledger, input
     * scope, frozen output and topology. Never replay an ambiguous commit, a terminal
     * payment, or an energy reservation that resetMachine has returned to another owner.
     */
    static boolean keep(ResourceLocation machine, CompoundTag saved, boolean interrupted) {
        if (outstanding(machine, saved)) return true;
        if (!interrupted || !saved.getBoolean("active")) return false;
        String phase = saved.getCompound("execution_commit").getString("phase");
        if (!("READY".equals(phase) || "RESOURCE_PAID".equals(phase) || "WAITING_FINISH".equals(phase))) return false;
        var recipe = saved.getCompound("recipe");
        var id = ResourceLocation.tryParse(recipe.getString("recipeName"));
        if (id == null || (!FactoryRules.registered(machine) && SettlementRules.find(machine, id) == null)) return false;
        var data = recipe.getCompound("data");
        if (data.contains(PENDING) || data.getBoolean("prefetched_energy_reservation")
                || data.getBoolean("native_start_uncertain")) return false;
        if (!data.contains("prefetched_energy_allocations")) return true;
        // A completed, output-blocked job keeps its original allocation list even when all
        // FE is already spent. No reservation is released/restored for a zero balance.
        // Retain the original NBT for MMCR's own facet, amount and ledger checks on load.
        if (!"WAITING_FINISH".equals(phase) || !recipe.getBoolean("finishPending")
                || recipe.getInt("totalTick") <= 0 || recipe.getInt("tick") != recipe.getInt("totalTick")
                || data.contains("prefetched_energy_tick_consumed")) return false;
        var allocations = data.getList("prefetched_energy_allocations", Tag.TAG_COMPOUND);
        if (allocations.isEmpty()) return false;
        for (int i = 0; i < allocations.size(); i++) {
            var slot = allocations.getCompound(i);
            if (slot.getString("key").isBlank() || !slot.contains("amount", Tag.TAG_LONG)
                    || slot.getLong("amount") != 0 || slot.contains("uncertain_amount")
                    || !slot.contains("batch_amount", Tag.TAG_LONG) || slot.getLong("batch_amount") <= 0) return false;
        }
        return true;
    }

    @Nullable public static CompoundTag normal(ResourceLocation machine, CraftingRuntime lane,
            @Nullable CompoundTag deferred, HolderLookup.Provider registries, boolean interrupted) {
        if (deferred != null) return keep(machine, deferred, interrupted) ? deferred : null;
        if (!(interrupted ? lane.active() : outstanding(lane))) return null;
        var saved = new CompoundTag();
        lane.save(saved, registries);
        return keep(machine, saved, interrupted) ? saved : null;
    }

    @Nullable public static CompoundTag factory(ResourceLocation machine, FactoryRuntime factory,
            @Nullable CompoundTag deferred, HolderLookup.Provider registries, boolean interrupted) {
        if (deferred != null) return retainedLanes(machine, deferred, interrupted);
        if (factory.activeLaneCount() == 0) return null;
        for (var lane : factory.activeRuntimes()) {
            if (!(interrupted ? lane.active() : outstanding(lane))) continue;
            var saved = new CompoundTag();
            factory.save(saved, registries);
            return retainedLanes(machine, saved, interrupted);
        }
        return null;
    }

    @Nullable static CompoundTag retainedLanes(ResourceLocation machine, CompoundTag saved, boolean interrupted) {
        int count = Math.min(FactoryRuntime.MAX_LANES, saved.getInt("lane_count"));
        CompoundTag retained = null;
        int next = 0;
        for (int i = 0; i < count; i++) {
            var lane = saved.getCompound("lane_" + i);
            if (!keep(machine, lane.getCompound("runtime"), interrupted)) continue;
            if (retained == null) {
                retained = new CompoundTag();
                if (saved.contains("lane_limit")) retained.putInt("lane_limit", saved.getInt("lane_limit"));
                retained.putBoolean("paused", saved.getBoolean("paused"));
            }
            // Compact the container only. Spec names and persisted lane ids are part of the native NBT.
            retained.put("lane_" + next++, lane);
        }
        if (retained != null) retained.putInt("lane_count", next);
        return retained;
    }

    /** Mark first so a synchronous save inside an external callback cannot lose the outstanding step. */
    public static boolean settle(ActiveMachineRecipe order, RecipeCommitLedger payment, BooleanSupplier operation) {
        if (!order.isFinishPending() || !payment.state().outputPaid()) return false;
        var data = order.getDataCompound();
        data.putBoolean(PENDING, true);
        if (!operation.getAsBoolean()) return false;
        data.remove(PENDING);
        return true;
    }

    /**
     * A catalog reload can remove or replace the recipe AFTER output was paid. MMCR's
     * ordinary loadForPool deliberately rejects that case. Recover only the last external
     * step from a validated terminal snapshot. Never revive a new or unfinished job here.
     */
    public static ActiveMachineRecipe.LoadResult recoverPaid(ActiveMachineRecipe.LoadResult original,
            ResourceLocation machine, CompoundTag saved, HolderLookup.Provider registries, ResourceLocation pool) {
        if (original.successful() || !outstanding(machine, saved)) return original;
        var tag = saved.getCompound("recipe");
        if (!tag.getBoolean("has_recipe_definition")) return original;
        // load() verifies the embedded recipe id, version, fingerprint, effective definition and progress.
        var snapshot = ActiveMachineRecipe.load(tag, registries);
        var order = snapshot.recipe();
        if (order == null || !pending(order) || !pool.equals(order.getRecipe().recipePoolId())) return original;
        var checked = new RecipeCommitLedger();
        if (!checked.load(saved, order.getTick(), true) || !checked.state().outputPaid()) return original;
        // The caller still runs its own ledger, input-plan, prefetch and scope checks.
        return snapshot;
    }

    /** A manual pool switch discards all lanes in 0.2.6. Never abandon an external receipt. */
    public static boolean hasOutstanding(ResourceLocation machine, CraftingRuntime normal, FactoryRuntime factory,
            @Nullable CompoundTag savedNormal, @Nullable CompoundTag savedFactory) {
        if (outstanding(machine, savedNormal) || outstanding(normal)) return true;
        if (savedFactory != null) {
            int count = Math.min(FactoryRuntime.MAX_LANES, savedFactory.getInt("lane_count"));
            for (int i = 0; i < count; i++) {
                if (outstanding(machine, savedFactory.getCompound("lane_" + i).getCompound("runtime"))) return true;
            }
        }
        if (factory.activeLaneCount() > 0) {
            for (var lane : factory.activeRuntimes()) if (outstanding(lane)) return true;
        }
        return false;
    }
}
