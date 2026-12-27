package dev.mmcrextra.api.factory;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;

/** Server-side bridge on MMCR controllers. Only call after authorizing and saving a changed setting. */
public interface FactoryControl {
    /** Discard only when the machine explicitly invalidates existing work on a mode change. */
    void mmcrExtra$settingsChanged(boolean discardWork, boolean refreshSignal);

    boolean mmcrExtra$restoring();

    boolean mmcrExtra$hasActiveLane();

    /** After native hosted eligibility, exclude any implicit spare lane. Busy lanes can still queue. */
    boolean mmcrExtra$checkFixedLanes(MachineRecipe recipe);

    /** For read-only menu presentation. Avoid enumerating active lanes when only a boolean is needed. */
    CraftingRuntime mmcrExtra$firstActiveLane();
}
