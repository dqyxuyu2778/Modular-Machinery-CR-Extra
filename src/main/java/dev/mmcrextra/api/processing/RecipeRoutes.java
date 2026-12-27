package dev.mmcrextra.api.processing;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.block.MachineControllerBlock;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BinaryOperator;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Startup writes publish one immutable table. The recipe id is checked first so that
 * unrelated jobs never resolve the host or build a controller execution snapshot.
 * Keys survive reload. No active recipe, inventory or level is indexed here.
 */
final class RecipeRoutes<T> {
    private volatile Map<ResourceLocation, Map<ResourceLocation, T>> byRecipe = Map.of();

    void register(ResourceLocation machine, ResourceLocation recipe, T hook) {
        merge(machine, recipe, hook, (prior, next) -> {
            throw new IllegalArgumentException("Duplicate rule for " + machine + " / " + recipe);
        });
    }

    synchronized void merge(ResourceLocation machine, ResourceLocation recipe, T hook, BinaryOperator<T> combine) {
        Objects.requireNonNull(recipe);
        var owners = new HashMap<>(byRecipe.getOrDefault(recipe, Map.of()));
        owners.merge(Objects.requireNonNull(machine), Objects.requireNonNull(hook),
                (a, b) -> Objects.requireNonNull(combine.apply(a, b)));
        var next = new HashMap<>(byRecipe);
        next.put(recipe, Map.copyOf(owners));
        byRecipe = Map.copyOf(next);
    }

    @Nullable T get(@Nullable ResourceLocation machine, @Nullable ResourceLocation recipe) {
        if (machine == null || recipe == null) return null;
        var owners = byRecipe.get(recipe);
        return owners == null ? null : owners.get(machine);
    }

    @Nullable T get(MachineControllerBlockEntity owner, @Nullable MachineRecipe recipe) {
        if (recipe == null) return null;
        var owners = byRecipe.get(recipe.id());
        if (owners == null) return null;
        // The block id is already bound even while restoring a lane. machineId() itself
        // calls runtimeSnapshot(), which may be in the process of being constructed.
        var id = owner.getBlockState().getBlock() instanceof MachineControllerBlock block
                ? block.machineId() : owner.machineId();
        return id == null ? null : owners.get(id);
    }
}
