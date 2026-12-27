package dev.mmcrextra.api.client.jei;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.resources.ResourceLocation;

/**
 * Client-only registration. Call register from a JEI plugin's registerIngredients callback,
 * before MMCR builds categories. Re-registering an owner atomically replaces its previous
 * routes. No recipe, world, controller or per-screen state belongs in this registry.
 */
public final class RecipePages {
    private static final Map<ResourceLocation, Routes> OWNERS = new HashMap<>();
    private static volatile Routes active = new Registration().snapshot();

    private RecipePages() {}

    public static final class Registration {
        private final Map<ResourceLocation, RecipePage> recipes = new HashMap<>();
        private final Map<ResourceLocation, RecipePage> pools = new HashMap<>();
        private final Map<ResourceLocation, RecipePageLayout> layouts = new HashMap<>();
        private final Map<ResourceLocation, UnaryOperator<MachineRecipe>> projections = new HashMap<>();

        private Registration() {}

        public void recipe(ResourceLocation recipe, RecipePage view) { add(recipes, recipe, view); }
        public void pool(ResourceLocation category, RecipePage view) { add(pools, category, view); }
        public void layout(ResourceLocation pool, RecipePageLayout layout) { add(layouts, pool, layout); }

        /** JEI display projection only. Never mutate the source recipe or change its identity. */
        public void projection(ResourceLocation recipe, UnaryOperator<MachineRecipe> project) {
            add(projections, recipe, project);
        }

        private static <T> void add(Map<ResourceLocation, T> map, ResourceLocation id, T handler) {
            if (map.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(handler)) != null)
                throw new IllegalArgumentException("Duplicate MMCR JEI route " + id);
        }

        private void merge(Routes other) {
            other.recipes.forEach(this::recipe);
            other.pools.forEach(this::pool);
            other.layouts.forEach(this::layout);
            other.projections.forEach(this::projection);
        }

        private Routes snapshot() {
            return new Routes(Map.copyOf(recipes), Map.copyOf(pools), Map.copyOf(layouts), Map.copyOf(projections));
        }
    }

    private record Routes(Map<ResourceLocation, RecipePage> recipes, Map<ResourceLocation, RecipePage> pools,
                          Map<ResourceLocation, RecipePageLayout> layouts,
                          Map<ResourceLocation, UnaryOperator<MachineRecipe>> projections) {}

    public static void register(ResourceLocation owner, Consumer<Registration> configure) {
        Objects.requireNonNull(owner);
        var entries = new Registration();
        configure.accept(entries);
        publish(owner, entries.snapshot());
    }

    /** Remove this plugin's routes on JEI runtime shutdown. */
    public static void unregister(ResourceLocation owner) {
        publish(Objects.requireNonNull(owner), null);
    }

    private static synchronized void publish(ResourceLocation owner, Routes replacement) {
        var combined = new Registration();
        OWNERS.forEach((id, routes) -> {
            if (!id.equals(owner)) combined.merge(routes);
        });
        if (replacement != null) combined.merge(replacement);
        var next = combined.snapshot();
        if (replacement == null) OWNERS.remove(owner);
        else OWNERS.put(owner, replacement);
        active = next;
    }

    /** Exact recipe wins. If that view declines, the native page handles the recipe. */
    public static RecipePage page(ResourceLocation category, ResourceLocation recipe) {
        var routes = active;
        var selected = recipe == null ? null : routes.recipes.get(recipe);
        return selected != null || category == null ? selected : routes.pools.get(category);
    }

    /** Returns null if the native dimensions and layout are unchanged. */
    public static RecipePageLayout layout(ResourceLocation pool) {
        return pool == null ? null : active.layouts.get(pool);
    }

    public static MachineRecipe project(MachineRecipe recipe) {
        if (recipe == null || recipe.id() == null) return recipe;
        var fn = active.projections.get(recipe.id());
        if (fn == null) return recipe;
        var projected = fn.apply(recipe);
        if (projected == null || !recipe.id().equals(projected.id())
                || !Objects.equals(recipe.recipePoolId(), projected.recipePoolId()))
            throw new IllegalArgumentException("MMCR JEI projection changed recipe or pool ID for " + recipe.id());
        return projected;
    }
}
