# Settlement hooks for MMCR 0.2.6

Use the upstream recipe behavior and requirements for admission, periodic costs, recipe output planning and `beforeFinish`. The callbacks below cover effects requiring the result of the native transaction. Register once at setup, under the relevant optional-mod gate. The index stores immutable IDs and handlers. Never capture a controller, level, order or a catalog recipe in a handler.

```java
SettlementRules.register(ResourceLocation.parse("example:machine"),
        ResourceLocation.parse("example:recipe"), (lane, order, current) -> {
            var receipt = order.getDataCompound();
            if (receipt.getBoolean("example:done")) return true;
            if (!current.getAsBoolean()) return false;
            // The external service must deduplicate its own transaction if it can throw after a write.
            if (!MyResource.tryCommit(lane.controller(), order)) return false;
            receipt.putBoolean("example:done", true);
            return true;
        });
```

A duplicate machine and recipe pair is rejected. Unregistered orders follow native MMCR. The API resides in `dev.mmcrextra.api.processing`. MMCR types from `internal` remain version-specific. Recheck these descriptors and invocation counts on a version change.

| Callback | Contract |
| --- | --- |
| `paid` | Ordinary and hosted pattern activation after native payment. Freeze business choices here. Never consume another input during replay. |
| `bound` | Initial binding, load and version refresh. Repeated calls must be read-only and safe. |
| `beforeOutput` | Called under the native finish guard on each attempt before output payment. Return `Delivery.RETRY` for recoverable conditions. Only a definitively obsolete unpaid output can use `CANCEL`. When a fixed output plan is necessary, supply the same frozen data on every retry. The close callback releases temporary claims for every exit. |
| `settle` | Native output has committed or the recipe deliberately discarded outputs. Recheck `current` before writes after callbacks. Return false to retry this external step without repeating the input, plan or output. Persist idempotency receipts in the order. |

`SettlementMixin` retains the original MMCR `TERMINAL` ledger only for a matching recipe marked `mmcr_extra:settlement_pending`. Native `finishAttempt` resumes directly at completion. Its uncertain `ERROR_PAUSED` execution stays paused. `SettlementRetryMixin` uses MMCR's existing scheduler to recheck registered external finish conditions after 20 ticks. Ordinary output-capacity notifications remain in place.

`SettlementControllerMixin` wraps the temporary `resetMachine(ZZZ)` path. It delegates normal reset and invalidation, using the controller's native deferred NBT. A real block mismatch keeps only delivered but unsettled orders. A temporarily missing part of a registered build can also retain valid active orders whose input commit is unambiguous. The original catalog, execution plan, input scope and ledger are checked by MMCR on reformation. Released energy-prefetch reservations are excluded from this recovery path. The original controller must still exist with compatible factory hardware. Manual cancellation, removed controllers and destruction keep their upstream semantics. Native lane identifiers, names, capacity and pause state are preserved. Verify the destruction callers, save fields, `FactoryRuntime.MAX_LANES` and deferred topology gate during upgrades.

Before merging a new rule, exercise failed payment, output backpressure, save and reload, recursive callbacks, delayed settlement, two conflicting resource users, mixed factory lanes and explicit cancellation. Keep special rollback and cancellation rules in the owning mod.

An external receipt may outlive a recipe catalog entry. The terminal fallback requires a registered route, the same recipe pool, a complete embedded order verified by the native codec, a pending marker and a native terminal ledger. It cannot restore an unfinished order against a missing definition. Only a delivered order can stop relying on the original input bus location. No replacement inventory is used for a fresh input debit.
