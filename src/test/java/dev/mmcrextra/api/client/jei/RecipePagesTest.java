package dev.mmcrextra.api.client.jei;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class RecipePagesTest {
    private static final ResourceLocation A = ResourceLocation.parse("example:a");
    private static final ResourceLocation B = ResourceLocation.parse("example:b");
    private static final ResourceLocation POOL = ResourceLocation.parse("example:pool");
    private static final ResourceLocation RECIPE = POOL.withSuffix("/one");

    private static final class View implements RecipePage {
        @Override public void setRecipe(IRecipeLayoutBuilder builder, MachineRecipeDisplay display,
                                        IFocusGroup focuses, int width, int height) {}
    }

    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach void clear() {
        RecipePages.unregister(A);
        RecipePages.unregister(B);
    }

    @Test void exactRecipeTakesPrecedenceAndReplacementDropsStaleRoutes() {
        var base = new View();
        var special = new View();
        RecipePages.register(A, r -> r.pool(POOL, base));
        RecipePages.register(B, r -> r.recipe(RECIPE, special));
        assertSame(special, RecipePages.page(POOL, RECIPE));
        assertSame(base, RecipePages.page(POOL, A));
        assertNull(RecipePages.page(A, B));
        RecipePages.register(B, r -> r.recipe(B, special));
        assertSame(base, RecipePages.page(POOL, RECIPE));
        assertSame(special, RecipePages.page(POOL, B));
        RecipePages.unregister(A);
        assertNull(RecipePages.page(POOL, RECIPE));
        assertSame(special, RecipePages.page(POOL, B));
    }

    @Test void duplicatesNeverPartiallyReplaceAnotherRegistration() {
        var original = new View();
        RecipePages.register(A, r -> r.pool(POOL, original));
        assertThrows(IllegalArgumentException.class, () -> RecipePages.register(B, r -> {
            r.recipe(RECIPE, new View());
            r.pool(POOL, new View());
        }));
        assertSame(original, RecipePages.page(POOL, RECIPE));
        assertThrows(IllegalArgumentException.class, () -> RecipePages.register(A, r -> {
            r.recipe(RECIPE, new View());
            r.recipe(RECIPE, new View());
        }));
        assertSame(original, RecipePages.page(POOL, RECIPE));
    }

    @Test void dimensionsAreLiveAndSeparateFromPageSelection() {
        RecipePages.register(A, r -> r.layout(POOL, new RecipePageLayout() {
            @Override public int height(int original) { return Math.max(180, original); }
        }));
        var frame = RecipePages.layout(POOL);
        assertFalse(frame.metadataTooltip(null, null, null, 0, 0));
        assertEquals(168, frame.width(168));
        assertEquals(180, frame.height(150));
        assertEquals(220, frame.height(220));
        assertNull(RecipePages.layout(B));
        assertNull(RecipePages.page(POOL, RECIPE));
    }

    @Test void projectionChecksIdentityAndReadsTheCurrentRecipe() {
        var first = recipe(POOL, 40);
        var reloaded = recipe(POOL, 70);
        assertSame(first, RecipePages.project(first));
        RecipePages.register(A, r -> r.projection(RECIPE, source -> recipe(POOL, source.tickTime() + 1)));
        assertEquals(41, RecipePages.project(first).tickTime());
        assertEquals(71, RecipePages.project(reloaded).tickTime());
        assertEquals(40, first.tickTime());
        RecipePages.register(A, r -> r.projection(RECIPE, source -> source.withId(B)));
        assertThrows(IllegalArgumentException.class, () -> RecipePages.project(first));
        RecipePages.register(A, r -> r.projection(RECIPE, source -> recipe(B, 10)));
        assertThrows(IllegalArgumentException.class, () -> RecipePages.project(first));
        RecipePages.unregister(A);
        assertSame(reloaded, RecipePages.project(reloaded));
    }

    private static MachineRecipe recipe(ResourceLocation pool, int ticks) {
        return new MachineRecipe(RECIPE, pool, ticks, List.of(), List.of(), List.of(), 0, 1, false, false, false, Set.of());
    }
}
