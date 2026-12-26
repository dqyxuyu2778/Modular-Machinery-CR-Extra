package dev.mmcrextra.mixin;

import cn.howxu.mmcr.api.machine.BlockArray;
import cn.howxu.mmcr.api.machine.CompiledMachinePattern;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets="cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity$CandidatePattern",remap=false)
public interface CandidateViewMixin extends dev.mmcrextra.attachment.CandidateView {
    @Accessor("pattern") BlockArray extra$pattern();
    @Accessor("compiled") CompiledMachinePattern extra$compiled();
    @Accessor("rollFacing") Direction extra$rollFacing();
}
