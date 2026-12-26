package dev.mmcrextra.attachment;

import cn.howxu.mmcr.api.machine.BlockArray;
import cn.howxu.mmcr.api.machine.CompiledMachinePattern;
import net.minecraft.core.Direction;

public interface CandidateView {
    BlockArray extra$pattern();
    CompiledMachinePattern extra$compiled();
    Direction extra$rollFacing();
}
