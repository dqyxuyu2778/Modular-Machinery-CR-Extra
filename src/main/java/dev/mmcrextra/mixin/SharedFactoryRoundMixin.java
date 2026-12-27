package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.recipe.RecipeSearchResult;
import cn.howxu.mmcr.internal.recipe.AsyncRequirementPlanner;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.mmcrextra.factory.FactoryBudget;
import dev.mmcrextra.factory.FactoryOffers;
import dev.mmcrextra.factory.IntegratedControllers;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The continuation has returned to the server thread. Only read the proven matches of this batch. */
@Mixin(targets = "cn.howxu.mmcr.internal.runtime.ControllerRecipeRuntime$Round", remap = false)
abstract class SharedFactoryRoundMixin {
    // Bind the only submission in Round, including synthetic continuations regardless of javac numbering.
    @WrapOperation(method = "*", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity;submitRecipeCandidate(Lcn/howxu/mmcr/api/recipe/RecipeSearchResult;Ljava/util/function/Consumer;)V"))
    private void mmcrExtra$divide(MachineControllerBlockEntity controller, RecipeSearchResult candidate,
            Consumer<Boolean> done, Operation<Void> submit, @Local AsyncRequirementPlanner.SearchBatch batch,
            @Share("mmcrExtraOffers") LocalRef<FactoryOffers> cached) {
        if (!IntegratedControllers.shares(controller) || batch.matches().size() <= 1) {
            submit.call(controller, candidate, done);
            return;
        }
        var budget = (FactoryBudget) (Object) controller.recipeRuntime();
        long room = budget.mmcrExtra$room();
        if (room == 0) { done.accept(false); return; }
        FactoryOffers offers = cached.get();
        if (offers == null) {
            offers = new FactoryOffers(controller, batch.matches(), room);
            cached.set(offers);
        }
        long share = offers.next(candidate, room);
        if (share <= 0) { done.accept(false); return; }
        long previous = budget.mmcrExtra$exchangeLimit(share);
        try {
            submit.call(controller, candidate, done);
        } finally {
            budget.mmcrExtra$exchangeLimit(previous);
        }
    }
}
