package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.machine.Machine;
import cn.howxu.mmcr.internal.runtime.ComponentRuntime;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.mmcrextra.batch.BatchSupport;
import dev.mmcrextra.factory.IntegratedControllers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ComponentRuntime.class, remap = false)
abstract class IntegratedComponentsMixin implements IntegratedControllers.Binding {
    @Unique private IntegratedControllers.Mode mmcrExtra$mode = IntegratedControllers.Mode.EXTERNAL;

    @Unique private MachineControllerBlockEntity mmcrExtra$integratedOwner;

    @Override public void mmcrExtra$bindFactory(IntegratedControllers.Mode mode, MachineControllerBlockEntity owner) {
        mmcrExtra$mode = mode;
        mmcrExtra$integratedOwner = mode == IntegratedControllers.Mode.EXTERNAL ? null : owner;
    }
    @Override public IntegratedControllers.Mode mmcrExtra$factoryMode() { return mmcrExtra$mode; }

    // The menu, native lane scheduler, packet snapshots and NBT rebind all ask this question.
    @ModifyReturnValue(method = "hasFactoryScheduler", at = @At("RETURN"))
    private boolean mmcrExtra$integrated(boolean physical) {
        // FactoryControllerMenu.stillValid requires a formed machine. Read the
        // structure directly (not runtimeSnapshot, which calls this method).
        // This also keeps the menu kind in ControllerMenuOpenData in sync.
        return mmcrExtra$mode.schedulerPresent(physical,
                mmcrExtra$integratedOwner != null && mmcrExtra$integratedOwner.currentStructureSnapshot().formed());
    }

    @ModifyReturnValue(method = "maxParallelism", at = @At("RETURN"))
    private long mmcrExtra$builtinParallelism(long physical, Machine machine) {
        if (machine == null) return physical;
        // One return hook. A batch is a longer reservation, never extra shared capacity.
        int time = BatchSupport.maxTime((ComponentRuntime) (Object) this);
        return BatchSupport.window(physical, mmcrExtra$mode == IntegratedControllers.Mode.SHARED,
                machine.maxParallelism(), machine.parallelizable(),
                time, time > 0 && BatchSupport.readingBase());
    }
}
