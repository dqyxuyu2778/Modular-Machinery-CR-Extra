package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.machine.definition.RecipeBehavior;
import cn.howxu.mmcr.api.machine.definition.RecipeStartContext.ExecutionSnapshot;
import cn.howxu.mmcr.internal.runtime.ControllerRuntimeSnapshot;
import cn.howxu.mmcr.api.recipe.InputScope;
import cn.howxu.mmcr.api.recipe.EffectiveRecipe;
import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalLongRef;
import dev.mmcrextra.api.processing.ParallelLimits;
import dev.mmcrextra.batch.BatchSupport;
import dev.mmcrextra.factory.FactoryBudget;
import dev.mmcrextra.factory.IntegratedControllers;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftingRuntime.class, remap = false)
abstract class SharedFactoryQuoteMixin implements FactoryBudget.Claim {
    @Unique private static final String SUBMIT =
            "submitCandidate(Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLcn/howxu/mmcr/api/recipe/InputScope;"
                    + "Ljava/util/function/BooleanSupplier;Ljava/util/function/Consumer;Ljava/util/function/DoubleSupplier;)V";
    @Shadow @Final private MachineControllerBlockEntity controller;
    @Shadow private CraftingRuntime.PreparedStart pendingPaymentStart;
    @Shadow private CraftingRuntime.PreparedStart pendingPatternStart;
    @Shadow public abstract long parallelism();

    @Override public long mmcrExtra$claim() {
        // A pattern can occur in all three fields while committing. Count it exactly once.
        return Math.max(parallelism(), Math.max(FactoryBudget.claim(pendingPaymentStart),
                FactoryBudget.claim(pendingPatternStart)));
    }

    @ModifyVariable(method = SUBMIT, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1, allow = 1)
    private long mmcrExtra$request(long maximum, @Local(argsOnly = true) MachineRecipe recipe) {
        if (IntegratedControllers.shares(controller))
            maximum = ((FactoryBudget) (Object) controller.recipeRuntime()).mmcrExtra$limit(maximum);
        return ParallelLimits.request(controller, recipe, maximum);
    }

    // MMCR has already intersected the request with definition.parallelismLimit().
    // A zero quote must not reach PlanningContext, which requires a positive amount.
    @Inject(method = SUBMIT, at = @At(value = "INVOKE",
            target = "Lcn/howxu/mmcr/internal/runtime/CraftingRuntime;startInputIndexes(Ljava/util/List;Ljava/util/List;)Ljava/util/List;"),
            cancellable = true, require = 1, allow = 1)
    private void mmcrExtra$price(MachineRecipe recipe, long maximum, InputScope scope, BooleanSupplier valid,
                                 Consumer<Boolean> completion, DoubleSupplier random, CallbackInfo ci,
                                 @Local EffectiveRecipe definition,
                                 @Local(name = "execution") ExecutionSnapshot execution,
                                 @Local(name = "limit") LocalLongRef limit,
                                 @Local(name = "snapshot") ControllerRuntimeSnapshot snapshot) {
        long allowed = limit.get();
        if (IntegratedControllers.shares(controller)) {
            // beforeStart may have reserved another lane after the initial request. Avoid a
            // second ledger traversal for machines without that callback.
            var machine = snapshot.structure().machine();
            if (machine == null) machine = snapshot.structure().configuredMachine();
            if (machine != null && machine.behavior() instanceof RecipeBehavior behavior && behavior.hasBeforeStart()) {
                allowed = ((FactoryBudget) (Object) controller.recipeRuntime()).mmcrExtra$limit(allowed);
            }
        }
        allowed = BatchSupport.afterStart(controller, definition, execution.duration(), allowed);
        long bounded = ParallelLimits.quote(controller, recipe, execution, allowed);
        if (bounded == 0) {
            completion.accept(false);
            ci.cancel();
        } else {
            limit.set(bounded);
        }
    }

    // Price the actual execution, including a duration/output changed by beforeStart,
    // before the first native request for a view of the entrusted input. The upstream
    // exact wrapper still compares the final plan to the original request and releases it.
    @Inject(method = "preparePatternStart(Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLjava/util/List;"
            + "Lnet/minecraft/core/BlockPos;Ljava/util/function/LongFunction;)"
            + "Lcn/howxu/mmcr/internal/runtime/CraftingRuntime$PreparedStart;",
            at = @At(value = "INVOKE", target = "Lcn/howxu/mmcr/api/machine/definition/RecipeStartContext$ExecutionSnapshot;requirements()Ljava/util/List;"),
            cancellable = true, require = 1, allow = 1)
    private void mmcrExtra$pricePattern(CallbackInfoReturnable<CraftingRuntime.PreparedStart> ci,
            @Local EffectiveRecipe definition, @Local ExecutionSnapshot execution,
            @Local(name = "effectiveParallelism") LocalLongRef maximum) {
        long allowed = maximum.get();
        if (IntegratedControllers.shares(controller))
            allowed = Math.min(allowed, ((FactoryBudget) (Object) controller.recipeRuntime()).mmcrExtra$room());
        var recipe = definition.source();
        allowed = ParallelLimits.request(controller, recipe, allowed);
        allowed = BatchSupport.afterStart(controller, definition, execution.duration(), allowed);
        allowed = ParallelLimits.quote(controller, recipe, execution, allowed);
        if (allowed == 0) ci.setReturnValue(null);
        else maximum.set(allowed);
    }

    @Inject(method = "reservePatternStart()Z", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void mmcrExtra$acceptPattern(CallbackInfoReturnable<Boolean> ci) {
        var plan = pendingPatternStart;
        if (plan == null) return;
        long available = plan.recipe().parallelismLimit();
        if (IntegratedControllers.shares(controller))
            available = Math.min(available, ((FactoryBudget) (Object) controller.recipeRuntime()).mmcrExtra$room());
        if (!ParallelLimits.fits(controller, plan.recipe().source(), plan.effective(), plan.plan().parallelism(), available))
            ci.setReturnValue(false);
    }
}
