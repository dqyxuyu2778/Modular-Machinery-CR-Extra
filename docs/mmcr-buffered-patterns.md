# Buffered AE2 pattern delivery

Scope is limited to the buffered type II ports. AE2 is optional. The existing `has("ae2")` mixin gates and the original menu, packet IDs, page sizes and encoded slot layout stay in place. The tested baseline is MMCR `0.2.6+dev-9b20979ad` with AE2 `19.2.19`.

## Upstream boundaries

| Classification | Contract and decision |
| --- | --- |
| A | No complete stable API replaces the type II queue. There is no equivalent in `publicapi`. |
| B | `api.compat.appliedenergistics2.BulkPatternProvider` quotes copies at the caller side. A quote does not reserve resources. Keep MMCR's native bulk calculation and its validation of each AE2 input slot. Never call the provider recursively from the receiving machine. |
| B | `HostedPatternInventory`, `AE2NativeAdapters.copyForSimulation` and the controller probe methods are version-specific compatibility or internal implementation classes. Reconfirm all descriptors and behavior when upgrading. Java visibility alone gives no stability guarantee. |
| C | `previewHostedPattern` requires an available lane. `probeHostedPattern` may update factory state. Neither substitutes for checking whether a new order can wait behind an occupied lane. The existing `SensorAdmission.canBuffer` uses current pool membership, `supportsPatternRecipe`, `effectivePatternRecipe`, `patternOutputsMatch` and current sensor state. |
| C | `PatternPagesMixin` directs the validated native button action to this port only. The upstream group action also refunds mirror members. `BufferedPatternEntityMixin` carries pending materials on dismantle and excludes the private queue from update tags. |
| D | `BufferedCraftingMixin` reuses the successful native validation and output hints at the final quote return. Only gate `FIRST`, which bypasses those checks upstream, needs its own single-copy fallback. The subsequent push rechecks current conditions independently. |
| E | No new global extension point. The existing server-thread FIFO owns at most 64 deliveries and 256 keys per delivery. Each bulk dispatch occupies one entry. |

## Drop ownership during network callbacks

The type II port owns its queue, MMCR's hosted groups and AE2's return slots separately. The existing block item is the sole carrier on dismantle. The port must never deposit a hosted refund in addition to dropping a second copy. Keep the slot and hosted serialization formats.

A storage provider can synchronously remove a port inside `MEStorage.insert`. At that instant the caller still has the original amount. `BufferedPatternEntityMixin` scopes the native hosted refund and `BufferedReturnMixin` scopes only the MMCR subclass of AE's return inventory. For the latter, check `source.machine()`, the node owner, the exact return inventory identity and the buffered port kind. A machine source can wrap a lambda. An ordinary AE supplier or a different grid must not be intercepted.

`RefundCarrier` defers only the matching item in the server drop event, honors cancellation and writes the remaining native amounts when the last call returns. The scope is local to the block entity. Clear event and entity references before spawning the carrier. Ordinary dismantling runs as before. On upgrades check whether MMCR still retains return slots during `clearContent()`, and how AE2 orders the callback and slot decrement. If either changes, revalidate both paths.

## Invariants

1. Native acceptance transfers the entire input array. A reentrant sender must never bypass the queue. Only the exact array handed off for the current head may enter native `pushPattern`. Queue snapshots exclude a consumed head even if a listener saves before the handoff returns.
2. A normal replay uses native input checks, current sensor admission and the native hosted ledger. Actual dispatch retains MMCR's planning, availability, aggregate sizing, reservation and payment guards. No resource amount, permission or execution plan survives as an acceptance cache.
3. In MMCR 0.2.6 `retire` and `refund` update native groups and publish `onHostedChange` without increasing `revision()`. Invalidate the shared hosted/returning count at the beginning of that callback, and after loading. Menu counters and acceptance use this same snapshot.
4. Readiness combines controller lifecycle, structure, capability, modifier, resource and component-state versions. It is only a retry hint. Server reloads and recipe catalog changes reopen checks. Blocked heads retain the existing 20-tick fallback and four-handoff budget. An undecodable definition waits for a retry or refund without repeatedly probing controllers.
5. Refund through the native return inventory with a cumulative, slot-aware projection. Leave a closed or full return inventory untouched. Commit changed slots and debit only accepted quantities before notifying listeners. Persist the remaining quantities in the original slot order and retain the local refund flag across restart.
6. Keep version 1 of `mmcr_extra_buffer`. An unreadable key, including AE2's missing-content sentinel, keeps the original NBT opaque until a compatible loader is available. Do not replay a readable prefix, substitute an item or delete a damaged suffix.

Run `BufferedPatternQueueTest` with AE2 in the test runtime. For in-game acceptance repeat a busy-lane bulk push, same-tick sensor change, close and reopen the return inventory, partial refund, dismantle and rejoin, server restart, and a separate mirror-port check, and a storage callback that removes the port during both kinds of refund. For zero, partial and full acceptances verify the sum in storage, loose drops and the block item, then place the item and check the final balance again.

For pools registered with `baseRecipes(ids, false)`, the two hosted probes can count an empty thread position before a lane exists. The Extra gate checks the installed lanes with the native eligibility method and the installed count as the upper bound. It does not require idleness for buffering. Verify a rejected item stays with the caller, a permitted dynamic lane starts normally, and a second accepted job on a busy base lane is delivered once after the first finishes.
