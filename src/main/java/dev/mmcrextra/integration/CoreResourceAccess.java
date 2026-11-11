package dev.mmcrextra.integration;
import net.minecraft.resources.ResourceLocation;
import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.PlanningReservations;
public interface CoreResourceAccess extends MachineCapability {
 long available(ResourceLocation key,boolean insert,PlanningReservations reservations);
 boolean reserve(ResourceLocation key,long amount,boolean insert,PlanningReservations reservations);
 boolean transfer(ResourceLocation key,long amount,boolean insert);
}
