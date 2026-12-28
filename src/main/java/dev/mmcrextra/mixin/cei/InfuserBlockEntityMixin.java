package dev.mmcrextra.mixin.cei;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.mmcrextra.integration.cei.InfusionEnvironment;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfuserBlockEntity;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfusionStats;

@Mixin(value = InfuserBlockEntity.class, remap = false)
abstract class InfuserBlockEntityMixin {
    // CEI discards the RecipeHolder before calling match and apply. Keep the ID, never the
    // recipe itself. These two invocations are the CEI and Apothic cache fills, not each search.
    @ModifyExpressionValue(method = "collectRecipeCache(Lnet/minecraft/world/level/Level;)V",
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/recipe/RecipeFinder;get(Ljava/lang/Object;Lnet/minecraft/world/level/Level;Ljava/util/function/Predicate;)Ljava/util/List;"),
            require = 2, allow = 2)
    private static List<RecipeHolder<? extends Recipe<?>>> mmcrExtra$keepIds(List<RecipeHolder<? extends Recipe<?>>> holders) {
        InfusionEnvironment.remember(holders);
        return holders;
    }

    @Inject(method = "getMatchingRecipes()Ljava/util/List;", at = @At("RETURN"))
    private void mmcrExtra$selection(CallbackInfoReturnable<List<Recipe<?>>> result) {
        var env = ((InfuserBlockEntity) (Object) this).getBehaviour(InfusionEnvironment.TYPE);
        if (env != null) env.selected(result.getReturnValue());
    }

    @WrapOperation(method = "updateInfusionStats()Z", at = @At(value = "INVOKE",
            target = "Ldev/shadowsoffire/apothic_enchanting/table/EnchantmentTableStats;gatherStats(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Ldev/shadowsoffire/apothic_enchanting/table/EnchantmentTableStats;"),
            require = 1, allow = 1)
    private EnchantmentTableStats mmcrExtra$gather(LevelReader level, BlockPos center, Operation<EnchantmentTableStats> original) {
        var env = ((InfuserBlockEntity) (Object) this).getBehaviour(InfusionEnvironment.TYPE);
        return env != null && env.enabled() ? env.nativePoll(center) : original.call(level, center);
    }

    @WrapOperation(method = "addToGoggleTooltip(Ljava/util/List;Z)Z", at = @At(value = "INVOKE",
            target = "Lplus/dragons/createenchantmentindustry/integration/apothic_enchanting/common/processing/infuser/InfusionStats;addToGoggleTooltip(Ljava/util/List;Z)Z"),
            require = 1, allow = 1)
    private boolean mmcrExtra$goggles(InfusionStats stats, List<Component> tooltip, boolean sneaking, Operation<Boolean> original) {
        var env = ((InfuserBlockEntity) (Object) this).getBehaviour(InfusionEnvironment.TYPE);
        if (env == null) return original.call(stats, tooltip, sneaking);
        boolean showOriginal = env.showNativeLine();
        if (showOriginal) original.call(stats, tooltip, sneaking);
        env.addGoggles(tooltip, showOriginal);
        return true;
    }
}
