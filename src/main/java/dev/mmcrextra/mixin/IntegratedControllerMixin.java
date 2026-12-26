package dev.mmcrextra.mixin;

import cn.howxu.mmcr.internal.block.MachineControllerBlock;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.mmcrextra.factory.IntegratedControllers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MachineControllerBlockEntity.class, remap = false)
abstract class IntegratedControllerMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void mmcrExtra$bind(BlockPos pos, BlockState state, CallbackInfo ci) {
        var controller = (MachineControllerBlockEntity) (Object) this;
        if (state.getBlock() instanceof MachineControllerBlock block) {
            var target = (IntegratedControllers.Binding) (Object) controller.componentRuntime();
            target.mmcrExtra$bindFactory(IntegratedControllers.mode(block.machineId()), controller);
        }
    }

    // An integrated controller already includes its scheduler. No physical scheduler
    // or modifier should grow it past the machine's configured number of lanes.
    @ModifyReturnValue(method = "effectiveFactoryThreadLimit", at = @At("RETURN"))
    private int mmcrExtra$capLanes(int original) {
        var self = (MachineControllerBlockEntity) (Object) this;
        var mode = ((IntegratedControllers.Binding) (Object) self.componentRuntime()).mmcrExtra$factoryMode();
        if (mode == IntegratedControllers.Mode.EXTERNAL) return original;
        var structure = self.currentStructureSnapshot();
        var machine = structure.machine() == null ? structure.configuredMachine() : structure.machine();
        return machine == null ? original : Math.min(original, Math.max(1, machine.factoryThreadLimit()));
    }
}
