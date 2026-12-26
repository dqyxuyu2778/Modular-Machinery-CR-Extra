package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.runtime.ControllerRecipeRuntime;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.mmcrextra.factory.FactoryBudget;
import dev.mmcrextra.factory.IntegratedControllers;
import java.util.ArrayList;
import java.util.Collections;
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
        return FactoryBudget.unclaimed(controller.getMaxParallelism(),
                (Iterable<? extends FactoryBudget.Claim>) (Iterable<?>) occupied.keySet());
    }

    @ModifyReturnValue(method = "freeSlots", at = @At("RETURN"))
    private int mmcrExtra$available(int slots) {
        if (slots == 0 || !IntegratedControllers.shares(controller)) return slots;
        return (int) Math.min(slots, mmcrExtra$room());
    }

    @Inject(method = "track", at = @At("TAIL"))
    private void mmcrExtra$remember(CraftingRuntime started, CallbackInfo ci) {
        if (IntegratedControllers.shares(controller) && started.recipe() != null)
            mmcrExtra$lastStarted = started.recipe().id();
    }

    // More inputs than lanes: give the next equal-priority entry the first opportunity.
    // Never rotate MMCR's cached list itself, or change the priority of another recipe.
    @ModifyExpressionValue(method = "collect", at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity;recipesForMachine()Ljava/util/List;"))
    private List<MachineRecipe> mmcrExtra$fairTurn(List<MachineRecipe> recipes) {
        if (mmcrExtra$lastStarted == null || !IntegratedControllers.shares(controller)) return recipes;
        for (int i = 0; i < recipes.size() - 1; i++) {
            MachineRecipe previous = recipes.get(i);
            if (!previous.id().equals(mmcrExtra$lastStarted)) continue;
            int first = i, end = i + 1;
            while (end < recipes.size() && recipes.get(end).priority() == previous.priority()) end++;
            if (end == i + 1) return recipes;
            while (first > 0 && recipes.get(first - 1).priority() == previous.priority()) first--;
            var ordered = new ArrayList<>(recipes);
            Collections.rotate(ordered.subList(first, end), first - i - 1);
            return ordered;
        }
        return recipes;
    }
}
