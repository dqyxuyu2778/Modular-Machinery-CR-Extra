package dev.mmcrextra.integration.me;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEKey;
import appeng.helpers.externalstorage.GenericStackInv;
import cn.howxu.mmcr.api.capability.plan.PlanningReservations;

/** Same forward slot order as GenericStackInv in STORAGE mode. No shadow inventory across plans. */
public final class InterfaceReservations {
    private InterfaceReservations() {}

    public static long available(GenericStackInv storage, AEKey key, boolean insert, PlanningReservations plan) {
        if (key == null || !storage.isSupportedType(key.getType())) return 0;
        long sum = 0;
        for (int slot = 0; slot < storage.size(); ++slot) {
            long n = slotLimit(storage, slot, key, insert, plan);
            if (n >= Long.MAX_VALUE - sum) return Long.MAX_VALUE;
            sum += n;
        }
        return sum;
    }

    private static long slotLimit(GenericStackInv storage, int slot, AEKey key, boolean insert,
                                  PlanningReservations plan) {
        var actual = storage.getKey(slot);
        long amount = storage.getAmount(slot);
        long planned = plan.nativeAmount(storage, slot, amount);
        Object claimed = plan.nativeKey(storage, slot, actual);
        if (planned > 0 && !key.equals(claimed)) return 0;
        if (!insert) {
            if (planned == 0 || !key.equals(actual)) return 0;
            return Math.min(planned, storage.extract(slot, key, amount, Actionable.SIMULATE));
        }
        // Bound the request before simulation. AE's implementation adds amount to the stack.
        long max = storage.getMaxAmount(key);
        if (amount >= max || planned >= max) return 0;
        long add = storage.insert(slot, key, max - amount, Actionable.SIMULATE);
        return Math.max(0, amount + add - planned);
    }

    public static boolean reserve(GenericStackInv storage, AEKey key, long amount, boolean insert,
                                  PlanningReservations plan) {
        if (amount <= 0 || key == null || !storage.isSupportedType(key.getType())) return false;
        // Trial before marking the real ledger. A failure must not consume even the first slot.
        long left = amount;
        long[] bySlot = new long[storage.size()];
        int count = 0;
        while (left != 0 && count < bySlot.length) {
            long take = Math.min(left, slotLimit(storage, count, key, insert, plan));
            bySlot[count++] = take;
            left -= take;
        }
        if (left != 0) return false;
        for (int i = 0; i < count; i++) {
            if (bySlot[i] == 0) continue;
            boolean ok = insert
                ? plan.reserveNativeInsert(storage, i, key, storage.getKey(i), storage.getAmount(i),
                                           storage.getMaxAmount(key), bySlot[i])
                : plan.reserveNativeExtract(storage, i, key, storage.getKey(i), storage.getAmount(i), bySlot[i]);
            if (!ok) return false;
        }
        return true;
    }
}
