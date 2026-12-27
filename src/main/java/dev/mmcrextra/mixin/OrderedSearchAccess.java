package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.capability.CapabilitySnapshot;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.api.recipe.requirement.EnvironmentSnapshot;
import cn.howxu.mmcr.internal.recipe.AsyncRequirementPlanner;
import cn.howxu.mmcr.internal.recipe.EffectiveRecipeSet;
import cn.howxu.mmcr.internal.runtime.ControllerRuntimeSnapshot;
import java.util.List;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Same native capture, cache and proof pipeline, with a caller-supplied search order. */
@Mixin(value = AsyncRequirementPlanner.class, remap = false)
public interface OrderedSearchAccess {
    @Invoker("captureOrderedRecipeSearch")
    static AsyncRequirementPlanner.RecipeSearchRequest mmcrExtra$capture(
            ControllerRuntimeSnapshot state, List<MachineRecipe> recipes, long maximum,
            CapabilitySnapshot inputs, List<MachineModifier> modifiers, long version,
            EffectiveRecipeSet.Cache cache, boolean routingOmitted, @Nullable EnvironmentSnapshot environment) {
        throw new AssertionError();
    }
}
