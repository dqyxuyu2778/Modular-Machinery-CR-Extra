package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.machine.BlockArray;
import cn.howxu.mmcr.internal.block.MachineControllerBlock;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import cn.howxu.mmcr.internal.tile.MachineControllerRuntime;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.mmcrextra.api.factory.FactoryRules;
import dev.mmcrextra.api.processing.SettlementRules;
import dev.mmcrextra.processing.SettlementState;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Preserve registered orders across missing chunks. A real teardown retains only external debts. */
@Mixin(value = MachineControllerBlockEntity.class, remap = false)
abstract class SettlementControllerMixin {
    @Shadow @Final private MachineControllerRuntime runtime;
    @Shadow private CompoundTag pendingFactoryRuntimeInput;
    @Shadow private CompoundTag pendingCraftingRuntimeInput;
    @Shadow private HolderLookup.Provider pendingRuntimeRegistries;

    @Shadow private boolean isPatternAreaLoaded(BlockArray pattern) { throw new AssertionError(); }

    @WrapMethod(method = "resetMachine(ZZZ)V", require = 1, allow = 1)
    private void mmcrExtra$keepUnsettled(boolean clearFailure, boolean updateBlock, boolean invalidateCheck,
            Operation<Void> reset) {
        var controller = (MachineControllerBlockEntity)(Object)this;
        // In 0.2.6 the destruction and removal calls both pass updateBlock=false.
        if (!updateBlock || controller.isRemoved()
                || !(controller.getBlockState().getBlock() instanceof MachineControllerBlock block)
                || !(SettlementRules.hasRules(block.machineId()) || FactoryRules.registered(block.machineId()))) {
            reset.call(clearFailure, updateBlock, invalidateCheck);
            return;
        }
        var registries = pendingRuntimeRegistries;
        if (registries == null && controller.getLevel() instanceof ServerLevel world) registries = world.registryAccess();
        if (registries == null || controller.getLevel() != null && controller.getLevel().isClientSide()) {
            reset.call(clearFailure, updateBlock, invalidateCheck);
            return;
        }
        // MMCR uses this same area test for a dirty recheck and a safety check. The call is
        // read-only (hasChunk). Do not retain a running job on an actual block mismatch.
        var structure = controller.currentStructureSnapshot();
        boolean interrupted = structure.formed() && structure.pattern() != null
                && !isPatternAreaLoaded(structure.pattern());
        var normal = SettlementState.normal(block.machineId(), runtime.craftingRuntime(),
                pendingCraftingRuntimeInput, registries, interrupted);
        var factory = SettlementState.factory(block.machineId(), runtime.factoryRuntime(),
                pendingFactoryRuntimeInput, registries, interrupted);
        reset.call(clearFailure, updateBlock, invalidateCheck);
        if ((normal == null && factory == null) || controller.isRemoved()
                || pendingCraftingRuntimeInput != null || pendingFactoryRuntimeInput != null) return;
        pendingRuntimeRegistries = registries;
        pendingCraftingRuntimeInput = normal;
        pendingFactoryRuntimeInput = factory;
        controller.setChanged();
    }

    @Inject(method = "selectRecipePool(Lnet/minecraft/resources/ResourceLocation;)Z", at = @At("HEAD"),
            cancellable = true, require = 1, allow = 1)
    private void mmcrExtra$finishBeforePoolChange(CallbackInfoReturnable<Boolean> ci) {
        var controller = (MachineControllerBlockEntity)(Object)this;
        if (controller.getBlockState().getBlock() instanceof MachineControllerBlock block
                && SettlementRules.hasRules(block.machineId())
                && SettlementState.hasOutstanding(block.machineId(), runtime.craftingRuntime(), runtime.factoryRuntime(),
                        pendingCraftingRuntimeInput, pendingFactoryRuntimeInput)) ci.setReturnValue(false);
    }
}
