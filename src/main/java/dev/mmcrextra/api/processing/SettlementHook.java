package dev.mmcrextra.api.processing;

import cn.howxu.mmcr.api.recipe.ActiveMachineRecipe;
import cn.howxu.mmcr.internal.recipe.FrozenFinishBatch;
import cn.howxu.mmcr.internal.runtime.CraftingRuntime;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import org.jetbrains.annotations.Nullable;

/**
 * Server-thread extension for work that cannot be expressed by RecipeBehavior.beforeFinish.
 * Never retain a lane, controller or order. Keep receipts in the order's data compound.
 * Use MMCR's own beforeStart, per-tick requirements and output plans for ordinary I/O.
 */
@FunctionalInterface
public interface SettlementHook {
    /** Ordinary and pattern activation, once after input payment. Never called by load or rebind. */
    default void paid(CraftingRuntime lane, ActiveMachineRecipe order) {}

    /** Read-only observers may rebind here. Repeated calls for the same order must be harmless. */
    default void bound(CraftingRuntime lane, ActiveMachineRecipe order) {}

    /**
     * Called on every unpaid delivery attempt, including retries with cached delivery requirements.
     * An optional finite-resource claim lives only until this synchronous native attempt returns.
     * No external debit belongs here. Only CANCEL may discard a definitively stale, unpaid output.
     */
    default Delivery beforeOutput(CraftingRuntime lane, ActiveMachineRecipe order) {
        return Delivery.PROCEED;
    }

    /**
     * The ledger already records output payment, including explicit discardOutputs().
     * Return false to keep the same paid order and retry only this step. Recheck current before
     * writes that follow callbacks. Use an idempotent receipt for each external effect.
     */
    boolean settle(CraftingRuntime lane, ActiveMachineRecipe order, BooleanSupplier current);

    enum Action { PROCEED, RETRY, CANCEL }

    record Delivery(Action action, @Nullable FrozenFinishBatch frozen, Runnable release) implements AutoCloseable {
        private static final Runnable NONE = () -> {};
        public static final Delivery PROCEED = new Delivery(Action.PROCEED, null, NONE);
        public static final Delivery RETRY = new Delivery(Action.RETRY, null, NONE);
        public static final Delivery CANCEL = new Delivery(Action.CANCEL, null, NONE);

        public Delivery {
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(release, "release");
        }

        public static Delivery frozen(FrozenFinishBatch batch) {
            return new Delivery(Action.PROCEED, Objects.requireNonNull(batch), NONE);
        }

        @Override public void close() { release.run(); }
    }
}
