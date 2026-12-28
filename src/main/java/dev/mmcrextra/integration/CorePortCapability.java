package dev.mmcrextra.integration;

import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.facet.AvailabilityFacet;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.internal.capability.CapabilityFactories;
import net.minecraft.resources.ResourceLocation;
import java.util.Map;
import java.util.Set;

public final class CorePortCapability implements CoreResourceAccess, AvailabilityFacet {
    /** Kept free of AE types so that a non-AE installation can load regular ports. */
    public interface Slotted {
        long slottedAvailable(ResourceLocation key, boolean insert, PlanningReservations plan);
        boolean reserveSlots(ResourceLocation key, long n, boolean insert, PlanningReservations plan);
    }

    public final CorePortEntity port;
    // Identity-only view. A planning worker must not resolve the owning block entity.
    public final dev.mmcrextra.integration.apotheosis.ApotheosisStats.Probe enchanting;
    private final CapabilityView view;

    public CorePortCapability(CorePortEntity port) {
        this.port = port;
        this.enchanting = port.enchanting;
        this.view = CapabilityFactories.view(port.portKind.capabilityType(),
                CapabilityDirections.of(port.ioType()), Set.of(AvailabilityFacet.class));
    }

    @Override public Map<ResourceLocation, Fact> availability(ResourceLocation family) {
        return port.availability(family);
    }

    @Override public long available(ResourceLocation key, boolean insert, PlanningReservations plan) {
        if (port instanceof Slotted slots) return slots.slottedAvailable(key, insert, plan);
        if (!port.acceptsResource(key)) return 0;
        // Ports have one fixed direction. Withdrawals need only the key, never the total.
        if (!insert) return plan.nativeAmount(port, port.slot(key), port.amount(key));
        long total = port.storedAmount();
        long free = port.capacity() - plan.nativeAmount(port, 0, total);
        return free <= 0 ? 0 : Math.min(free, port.move(key, free, true, true));
    }

    @Override public boolean reserve(ResourceLocation key, long n, boolean insert, PlanningReservations plan) {
        if (port instanceof Slotted slots) return slots.reserveSlots(key, n, insert, plan);
        if (n <= 0 || !port.acceptsResource(key)) return false;
        if (!insert) {
            long actual = port.amount(key);
            return plan.reserveNativeExtract(port, port.slot(key), key, actual > 0 ? key : null, actual, n);
        }
        if (n > available(key, true, plan)) return false;
        // Regular output is a shared reservoir. One physical total prevents cross-key overbooking.
        var totalKey = port.portKind.familyId();
        long total = port.storedAmount();
        return plan.reserveNativeInsert(port, 0, totalKey, total > 0 ? totalKey : null, total, port.capacity(), n);
    }

    @Override public boolean transfer(ResourceLocation key, long n, boolean insert) {
        return n > 0 && port.move(key, n, insert, true) == n && port.move(key, n, insert, false) == n;
    }
    @Override public CapabilityType type() { return view.type(); }
    @Override public CapabilityDirections directions() { return view.directions(); }
    @Override public CapabilityView view() { return view; }
    @Override public CapabilityOperation prepare(CapabilityRequest request) {
        throw new UnsupportedOperationException("Use the typed port requirement");
    }
}
