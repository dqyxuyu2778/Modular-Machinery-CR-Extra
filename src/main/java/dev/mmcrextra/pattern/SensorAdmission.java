package dev.mmcrextra.pattern;

import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.recipe.EffectiveRecipe;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.internal.recipe.RequirementPlanner;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import dev.mmcrextra.api.factory.FactoryRules;
import dev.mmcrextra.integration.SensorPlan;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Check only the Extra sensor conditions. Never simulate or charge recipe ingredients here. */
public final class SensorAdmission {
    private SensorAdmission() {}

    public static boolean passes(MachineControllerBlockEntity controller, EffectiveRecipe recipe) {
        var conditions = conditions(recipe.requirements());
        // Preserve shared grid and aura reservations by planning all eligible lines together.
        return conditions.isEmpty() || new RequirementPlanner().plan(conditions,
                controller.componentRuntime().capabilities(), new PlanningContext(1, 0)).failure() == null;
    }

    static List<MachineRequirement> conditions(List<MachineRequirement> requirements) {
        MachineRequirement first = null;
        List<MachineRequirement> conditions = null;
        for (var requirement : requirements) {
            if (!(requirement instanceof SensorPlan.Admission rule) || !rule.checksPatternAdmission()) continue;
            if (first == null) {
                first = requirement;
                continue;
            }
            if (conditions == null) {
                conditions = new ArrayList<>(4);
                conditions.add(first);
            }
            conditions.add(requirement);
        }
        return conditions != null ? conditions : first == null ? List.of() : List.of(first);
    }

    /** Buffered ports accept work behind an occupied lane, but never for a missing/ineligible lane. */
    public static boolean canBuffer(List<MachineControllerBlockEntity> controllers, List<MachineOutput> hints) {
        return canBuffer(controllers, hints, null);
    }

    /** A persisted appearance link can outlive the actual port claim after rebuilding a machine. */
    public static boolean canBuffer(List<MachineControllerBlockEntity> controllers, List<MachineOutput> hints,
                                    @Nullable BlockPos sourcePort) {
        if (hints.isEmpty()) return false;
        for (var controller : controllers) {
            if (controller.isRemoved() || !controller.canPreviewHostedPatterns()
                    || sourcePort != null && !controller.currentRuntimeSnapshot().linkedPortPositions().contains(sourcePort)) {
                continue;
            }
            for (var recipe : controller.recipesForMachine()) {
                if (!controller.supportsPatternRecipe(recipe)) continue;
                var candidate = controller.effectivePatternRecipe(recipe);
                if (candidate != null && MachineControllerBlockEntity.patternOutputsMatch(candidate.outputs(), hints)
                        && FactoryRules.acceptsPattern(controller, recipe) && passes(controller, candidate)) return true;
            }
        }
        return false;
    }
}
