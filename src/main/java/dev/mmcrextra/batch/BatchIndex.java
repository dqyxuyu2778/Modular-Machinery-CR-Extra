package dev.mmcrextra.batch;

import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.internal.runtime.ComponentRuntime;
import java.util.ArrayList;
import java.util.List;

/** Replaced with the component snapshot. Never contains a Level or a recipe result cache. */
public final class BatchIndex {
    public interface Owner { BatchIndex extra$batchIndex(); }
    public static final BatchIndex EMPTY = new BatchIndex(List.of());

    private final List<BatchHatch> hatches;
    private volatile Modifiers extension;
    private record Modifiers(List<MachineModifier> base, List<MachineModifier> extended) {}
    private BatchIndex(List<BatchHatch> hatches) { this.hatches = hatches; }

    public static BatchIndex bind(ComponentRuntime runtime) {
        ArrayList<BatchHatch> found = null;
        for (var component : runtime.components()) {
            if (component.getContainer() instanceof BatchHatch hatch) {
                if (found == null) found = new ArrayList<>();
                found.add(hatch);
            }
        }
        return found == null ? EMPTY : new BatchIndex(List.copyOf(found));
    }

    public int maximum() {
        int time = 0;
        for (int i = 0; i < hatches.size(); i++) {
            var hatch = hatches.get(i);
            if (!hatch.isRemoved()) time = Math.max(time, hatch.maxTime());
        }
        return time;
    }

    public List<MachineModifier> modifiers(List<MachineModifier> base) {
        if (this == EMPTY || maximum() == 0) return base;
        var result = extension;
        if (result == null || result.base != base) {
            var list = new ArrayList<>(base);
            list.add(MachineModifier.parallelized(true));
            result = new Modifiers(base, List.copyOf(list));
            extension = result;
        }
        return result.extended;
    }
}
