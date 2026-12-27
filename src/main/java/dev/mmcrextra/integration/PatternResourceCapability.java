package dev.mmcrextra.integration;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEKey;
import appeng.helpers.externalstorage.GenericStackInv;
import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.internal.capability.CapabilityFactories;
import cn.howxu.mmcr.util.IOType;
/** Uses the requesting CPU's owned material slots, never an independent copy. */
public record PatternResourceCapability(GenericStackInv inventory,String family) implements CoreResourceAccess {
 public CapabilityType type(){return new CapabilityType(dev.mmcrextra.MMCRExtra.id(family));}
 public CapabilityDirections directions(){return CapabilityDirections.of(IOType.INPUT);}
 public CapabilityView view(){return CapabilityFactories.view(type(),directions());}
 public CapabilityOperation prepare(CapabilityRequest r){throw new UnsupportedOperationException("Typed recipe handler required");}
 @Override public long available(net.minecraft.resources.ResourceLocation id, boolean insert, PlanningReservations plan) {
  if (insert) return 0;
  var key = dev.mmcrextra.integration.me.ResourceKeys.key(family, id);
  return key == null ? 0 : available(key, plan);
 }

 // Read MMCR's current virtual slots. Only allocate() may mark an entrusted input debit.
 long available(AEKey key, PlanningReservations plan) {
  long total = 0;
  for (int slot = 0, size = inventory.size(); slot < size; slot++) {
   if (!key.equals(plan.nativeKey(inventory, slot, inventory.getKey(slot)))) continue;
   long amount = plan.nativeAmount(inventory, slot, inventory.getAmount(slot));
   if (amount >= Long.MAX_VALUE - total) return Long.MAX_VALUE;
   total += amount;
  }
  return total;
 }
 public boolean reserve(net.minecraft.resources.ResourceLocation id,long n,boolean insert,PlanningReservations r){var key=dev.mmcrextra.integration.me.ResourceKeys.key(family,id);return !insert&&key!=null&&allocate(key,n,r)==n;}
 private long allocate(AEKey key,long n,PlanningReservations r){long remaining=n;for(int slot=0;slot<inventory.size()&&remaining>0;slot++){
  var current=r.nativeKey(inventory,slot,inventory.getKey(slot));long amount=r.nativeAmount(inventory,slot,inventory.getAmount(slot));if(!key.equals(current))continue;long take=Math.min(remaining,amount);
  if(take>0&&r.reserveNativeExtract(inventory,slot,key,inventory.getKey(slot),inventory.getAmount(slot),take))remaining-=take;
 }return n-remaining;}
 public boolean transfer(net.minecraft.resources.ResourceLocation id,long n,boolean insert){var key=dev.mmcrextra.integration.me.ResourceKeys.key(family,id);return !insert&&key!=null&&inventory.extract(key,n,Actionable.SIMULATE,null)==n&&inventory.extract(key,n,Actionable.MODULATE,null)==n;}
}
