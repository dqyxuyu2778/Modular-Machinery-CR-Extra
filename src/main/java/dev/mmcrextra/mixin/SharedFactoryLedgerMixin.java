package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.capability.CapabilitySnapshot;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.api.recipe.RecipeRegistry;
import cn.howxu.mmcr.api.recipe.requirement.EnvironmentSnapshot;
import cn.howxu.mmcr.internal.recipe.AsyncRequirementPlanner;
import cn.howxu.mmcr.internal.recipe.EffectiveRecipeSet;
import cn.howxu.mmcr.internal.runtime.ControllerRuntimeSnapshot;
import cn.howxu.mmcr.internal.runtime.ControllerRecipeRuntime;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.mmcrextra.api.factory.FactoryRules;
import dev.mmcrextra.factory.FactoryBudget;
import dev.mmcrextra.factory.FactoryRotation;
import dev.mmcrextra.factory.IntegratedControllers;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ControllerRecipeRuntime.class, remap = false)
abstract class SharedFactoryLedgerMixin implements FactoryBudget {
    @Shadow @Final private MachineControllerBlockEntity controller;
    @Shadow @Final private Map<CraftingRuntime, ResourceLocation> occupied;

    // The allowance exists only during the synchronous native quote, never during an async wait.
    @Unique private long mmcrExtra$offer = Long.MAX_VALUE;
    @Unique private ResourceLocation mmcrExtra$lastStarted;

    @Override public long mmcrExtra$exchangeLimit(long allowance) {
        long previous = mmcrExtra$offer;
        mmcrExtra$offer = allowance;
        return previous;
    }

    @Override public long mmcrExtra$limit(long maximum) {
        return Math.min(Math.min(maximum, mmcrExtra$offer), mmcrExtra$room());
    }

    @Override @SuppressWarnings("unchecked")
    public long mmcrExtra$room() {
        // MMCR updates this map as starts are quoted, committed, cancelled, unbound and restored.
        // A payment can change without a different key, recipe or map size.
        return FactoryBudget.unclaimed(controller.getMaxParallelism(),
                (Iterable<? extends FactoryBudget.Claim>) (Iterable<?>) occupied.keySet());
    }

    @ModifyReturnValue(method = "freeSlots()I", require = 1, allow = 1, at = @At("RETURN"))
    private int mmcrExtra$available(int slots) {
        if (slots == 0 || !IntegratedControllers.shares(controller)) return slots;
        return (int) Math.min(slots, mmcrExtra$room());
    }

    @Inject(method = "track(Lcn/howxu/mmcr/internal/runtime/CraftingRuntime;)V", require = 1, allow = 1, at = @At("TAIL"))
    private void mmcrExtra$remember(CraftingRuntime started, CallbackInfo ci) {
        if (!IntegratedControllers.shares(controller)) return;
        var recipe = started.recipe();
        if (recipe != null) mmcrExtra$lastStarted = recipe.id();
    }

    // More inputs than lanes: give the next equal-priority entry the first opportunity.
    // Never rotate MMCR's cached list itself, or change the priority of another recipe.
    @ModifyExpressionValue(method = "collect(Lnet/minecraft/server/level/ServerLevel;Z)V", require = 1, allow = 1,
            at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity;recipesForMachine()Ljava/util/List;"))
    private List<MachineRecipe> mmcrExtra$fairTurn(List<MachineRecipe> recipes) {
        if (IntegratedControllers.shares(controller) && recipes.size() > 1) {
            // Use the upstream catalog's ordered view BEFORE occupied entries are removed.
            // This preserves ingredient-count ordering and avoids sorting every turn.
            recipes = RecipeRegistry.orderedCandidatesForPool(controller.currentRecipePoolId(), recipes);
            if (mmcrExtra$lastStarted != null) recipes = FactoryRotation.after(recipes, mmcrExtra$lastStarted);
        }
        return FactoryRules.filter(controller, null, recipes);
    }

    // captureRecipeSearch sorts by ID again before the async worker sees the candidates.
    // Bypass only that sort for shared factories, never the actual native capture.
    @WrapOperation(method = "collect(Lnet/minecraft/server/level/ServerLevel;Z)V", require = 1, allow = 1,
            at = @At(value = "INVOKE", target =
            "Lcn/howxu/mmcr/internal/recipe/AsyncRequirementPlanner;captureRecipeSearch("
            + "Lcn/howxu/mmcr/internal/runtime/ControllerRuntimeSnapshot;Ljava/util/List;J"
            + "Lcn/howxu/mmcr/api/capability/CapabilitySnapshot;Ljava/util/List;J"
            + "Lcn/howxu/mmcr/internal/recipe/EffectiveRecipeSet$Cache;"
            + "Lcn/howxu/mmcr/api/recipe/requirement/EnvironmentSnapshot;)"
            + "Lcn/howxu/mmcr/internal/recipe/AsyncRequirementPlanner$RecipeSearchRequest;"))
    private AsyncRequirementPlanner.RecipeSearchRequest mmcrExtra$ordered(
            ControllerRuntimeSnapshot state, List<MachineRecipe> recipes, long maximum,
            CapabilitySnapshot inputs, List<MachineModifier> modifiers, long version,
            EffectiveRecipeSet.Cache cache, EnvironmentSnapshot environment,
            Operation<AsyncRequirementPlanner.RecipeSearchRequest> original) {
        if (!IntegratedControllers.shares(controller) || recipes.size() < 2)
            return original.call(state, recipes, maximum, inputs, modifiers, version, cache, environment);
        return OrderedSearchAccess.mmcrExtra$capture(state, recipes, maximum,
                inputs, modifiers, version, cache, false, environment);
    }
}
