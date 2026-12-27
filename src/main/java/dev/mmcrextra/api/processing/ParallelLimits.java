package dev.mmcrextra.api.processing;

import cn.howxu.mmcr.api.machine.definition.RecipeStartContext.ExecutionSnapshot;
import cn.howxu.mmcr.api.recipe.EffectiveRecipe;
import cn.howxu.mmcr.api.recipe.MachineRecipe;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import java.util.List;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import net.minecraft.resources.ResourceLocation;

/**
 * Optional, read-only bounds on the native planner. Register during startup.
 * Operations may be called more than once (including pattern reservation).
 * Never pay, roll outputs or mutate inventories here. Zero means "cannot start".
 */
public final class ParallelLimits {
    private static final RecipeRoutes<Request> REQUESTS = new RecipeRoutes<>();
    private static final RecipeRoutes<Quote> QUOTES = new RecipeRoutes<>();

    private ParallelLimits() {}

    @FunctionalInterface
    public interface Request {
        long limit(MachineControllerBlockEntity controller, long maximum);
    }

    @FunctionalInterface
    public interface Quote {
        long limit(MachineControllerBlockEntity controller, ExecutionSnapshot execution, long maximum);
    }

    /** Before the native beforeStart callback, after any shared offer. */
    public static void onRequest(ResourceLocation machine, ResourceLocation recipe, Request rule) {
        REQUESTS.merge(machine, recipe, rule, ParallelLimits::chainRequests);
    }

    /** After beforeStart produced the actual requirements and before input pricing. */
    public static void onQuote(ResourceLocation machine, ResourceLocation recipe, Quote rule) {
        QUOTES.merge(machine, recipe, rule, ParallelLimits::chainQuotes);
    }

    static Request chainRequests(Request first, Request second) {
        return (host, max) -> {
            long allowed = narrow(max, first.limit(host, max));
            return allowed > 0 ? narrow(allowed, second.limit(host, allowed)) : 0;
        };
    }

    static Quote chainQuotes(Quote first, Quote second) {
        return (host, execution, max) -> {
            long allowed = narrow(max, first.limit(host, execution, max));
            return allowed > 0 ? narrow(allowed, second.limit(host, execution, allowed)) : 0;
        };
    }

    static long narrow(long maximum, long result) {
        return Math.max(0L, Math.min(maximum, result));
    }

    public static long request(MachineControllerBlockEntity host, MachineRecipe recipe, long maximum) {
        if (maximum <= 0) return 0;
        var rule = REQUESTS.get(host, recipe);
        return rule == null ? maximum : narrow(maximum, rule.limit(host, maximum));
    }

    public static long quote(MachineControllerBlockEntity host, MachineRecipe recipe, ExecutionSnapshot execution, long maximum) {
        if (maximum <= 0) return 0;
        if (execution != null) maximum = spellBound(execution.requirements(), maximum);
        var rule = QUOTES.get(host, recipe);
        return rule == null ? maximum : narrow(maximum, rule.limit(host, execution, maximum));
    }

    /** Pure projection. No start callbacks or reservations run in the AE preview path. */
    public static long preview(MachineControllerBlockEntity host, EffectiveRecipe effective) {
        var recipe = effective.source();
        long max = request(host, recipe, effective.parallelismLimit());
        if (max == 0) return 0;
        max = spellBound(effective.requirements(), max);
        var rule = QUOTES.get(host, recipe);
        if (rule == null) return max;
        // A beforeStart hook may supply a different execution. Price that only when it
        // exists. A projection must never reject inputs on the basis of a made-up plan.
        var machine = host.currentStructureSnapshot().machine();
        if (machine != null && machine.behavior() instanceof cn.howxu.mmcr.api.machine.definition.RecipeBehavior behavior
                && behavior.hasBeforeStart()) return max;
        var snapshot = new ExecutionSnapshot(effective.duration(), effective.requirements(), effective.outputs());
        return narrow(max, rule.limit(host, snapshot, max));
    }

    private static long spellBound(List<MachineRequirement> requirements, long maximum) {
        // A spell output is a single native cast, and its handler quotes exactly one.
        // MMCR normally plans only *inputs* now. Reject excess pattern copies (and
        // narrow ordinary work) before payment, including outputs supplied by beforeStart.
        if (maximum > 1) {
            for (int i = 0; i < requirements.size(); i++) {
                if (requirements.get(i) instanceof dev.mmcrextra.integration.CoreRequirement output
                        && output.kind().getPath().equals("spell")) {
                    maximum = 1;
                    break;
                }
            }
        }
        return maximum;
    }

    /** Check the exact plan MMCR prepared. Never split, rewrite or reserve it here. */
    public static boolean fits(MachineControllerBlockEntity host, MachineRecipe recipe, ExecutionSnapshot execution,
                               long copies, long available) {
        return copies > 0 && copies <= available && request(host, recipe, copies) == copies
                && quote(host, recipe, execution, copies) == copies;
    }
}
