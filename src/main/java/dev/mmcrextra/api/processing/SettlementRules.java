package dev.mmcrextra.api.processing;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Exact machine + recipe routes, shared with the parallelism API's indexing implementation. */
public final class SettlementRules {
    private static final RecipeRoutes<SettlementHook> ROUTES = new RecipeRoutes<>();

    private static volatile Set<ResourceLocation> owners = Set.of();

    private SettlementRules() {}

    /** Register once during mod setup. A conflicting owner cannot replace a pending order's hook. */
    public static synchronized void register(ResourceLocation machine, ResourceLocation recipe, SettlementHook hook) {
        ROUTES.register(machine, recipe, hook);
        if (!owners.contains(machine)) {
            var next = new HashSet<>(owners);
            next.add(machine);
            owners = Set.copyOf(next);
        }
    }

    /** Cheap coarse check before inspecting potentially many factory lanes at a structure reset. */
    public static boolean hasRules(ResourceLocation machine) {
        return machine != null && owners.contains(machine);
    }

    @Nullable public static SettlementHook find(MachineControllerBlockEntity owner, @Nullable MachineRecipe recipe) {
        return ROUTES.get(owner, recipe);
    }

    @Nullable public static SettlementHook find(@Nullable ResourceLocation machine, @Nullable ResourceLocation recipe) {
        return machine == null || recipe == null ? null : ROUTES.get(machine, recipe);
    }
}
