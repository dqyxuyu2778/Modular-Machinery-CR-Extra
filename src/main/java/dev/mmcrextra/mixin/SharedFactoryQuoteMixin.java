package dev.mmcrextra.mixin;

import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import dev.mmcrextra.factory.FactoryBudget;
import dev.mmcrextra.factory.IntegratedControllers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftingRuntime.class, remap = false)
abstract class SharedFactoryQuoteMixin implements FactoryBudget.Claim {
    @Shadow @Final private MachineControllerBlockEntity controller;
    @Shadow private CraftingRuntime.PreparedStart pendingPaymentStart;
    @Shadow private CraftingRuntime.PreparedStart pendingPatternStart;
    @Shadow public abstract long parallelism();

    @Override public long mmcrExtra$claim() {
        // A pattern can occur in all three fields while committing. Count it exactly once.
        return Math.max(parallelism(), Math.max(FactoryBudget.claim(pendingPaymentStart),
                FactoryBudget.claim(pendingPatternStart)));
    }

    @ModifyVariable(method = "submitCandidate(Lcn/howxu/mmcr/api/recipe/MachineRecipe;JLcn/howxu/mmcr/api/recipe/InputScope;Ljava/util/function/BooleanSupplier;Ljava/util/function/Consumer;Ljava/util/function/DoubleSupplier;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private long mmcrExtra$quote(long maximum) {
        if (!IntegratedControllers.shares(controller)) return maximum;
        return ((FactoryBudget) (Object) controller.recipeRuntime()).mmcrExtra$limit(maximum);
    }

    // ME reservations must either fit in their entirety or stay with the requester.
    @Inject(method = "reservePatternStart", at = @At("HEAD"), cancellable = true)
    private void mmcrExtra$acceptPattern(CallbackInfoReturnable<Boolean> ci) {
        if (pendingPatternStart != null && IntegratedControllers.shares(controller)
                && FactoryBudget.claim(pendingPatternStart) >
                   ((FactoryBudget) (Object) controller.recipeRuntime()).mmcrExtra$room())
            ci.setReturnValue(false);
    }
}
