package dev.mmcrextra.pattern;

import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.recipe.EffectiveRecipe;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.internal.recipe.RequirementPlanner;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.ArrayList;
import java.util.List;

/** Check only the Extra sensor conditions. Never simulate or charge recipe ingredients here. */
public final class SensorAdmission {
    private SensorAdmission() {}

    private static boolean applies(MachineRequirement r) {
        var id = r.type().id();
        if (!"mmcr_extra".equals(id.getNamespace())) return false;
        return switch (id.getPath()) {
            case "vis", "flux", "anvil_grid", "optical_beam", "dragon_breath", "biome", "radiation", "apotheosis", "dimension", "weather", "time", "moon_phase" -> true;
            default -> false;
        };
    }

    public static boolean passes(MachineControllerBlockEntity controller, EffectiveRecipe recipe) {
        List<MachineRequirement> conditions = null;
        for (var requirement : recipe.requirements()) {
            if (!applies(requirement)) continue;
            if (conditions == null) conditions = new ArrayList<>();
            conditions.add(requirement);
        }
        return conditions == null || new RequirementPlanner().plan(conditions,
                controller.componentRuntime().capabilities(), new PlanningContext(1, 0)).failure() == null;
    }

    /** Buffered ports accept work behind an occupied lane, but never for a missing/ineligible lane. */
    public static boolean canBuffer(List<MachineControllerBlockEntity> controllers, List<MachineOutput> hints) {
        if (hints.isEmpty()) return false;
        for (var controller : controllers) {
            if (!controller.canPreviewHostedPatterns()) continue;
            for (var recipe : controller.recipesForMachine()) {
                if (!controller.supportsPatternRecipe(recipe)) continue;
                var candidate = controller.effectivePatternRecipe(recipe);
                if (candidate != null && MachineControllerBlockEntity.patternOutputsMatch(candidate.outputs(), hints)
                        && passes(controller, candidate)) return true;
            }
        }
        return false;
    }
}
