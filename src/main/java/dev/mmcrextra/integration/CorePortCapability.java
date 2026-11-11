package dev.mmcrextra.integration;
import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.internal.capability.CapabilityFactories;
public final class CorePortCapability implements CoreResourceAccess {
 public final CorePortEntity port;
 public CorePortCapability(CorePortEntity port){this.port=port;}
 public long available(net.minecraft.resources.ResourceLocation key,boolean insert,PlanningReservations res){
  if(!port.acceptsResource(key))return 0;
  long total=res.nativeAmount(port,0,port.storedAmount());return insert?Math.max(0,port.capacity()-total):res.nativeAmount(port,port.slot(key),port.amount(key));
 }
 public boolean reserve(net.minecraft.resources.ResourceLocation key,long n,boolean insert,PlanningReservations res){int slot=port.slot(key);long actual=port.amount(key),total=port.storedAmount();var totalKey=dev.mmcrextra.MMCRExtra.id("buffer_total");
  return insert?res.reserveNativeInsert(port,slot,key,actual==0?null:key,actual,port.capacity(),n)&&res.reserveNativeInsert(port,0,totalKey,total==0?null:totalKey,total,port.capacity(),n):res.reserveNativeExtract(port,slot,key,actual==0?null:key,actual,n)&&res.reserveNativeExtract(port,0,totalKey,total==0?null:totalKey,total,n);
 }
 public boolean transfer(net.minecraft.resources.ResourceLocation key,long n,boolean insert){return port.move(key,n,insert,true)==n&&port.move(key,n,insert,false)==n;}
 @Override public CapabilityType type(){return port.portKind.capabilityType();}
 @Override public CapabilityDirections directions(){return CapabilityDirections.of(port.ioType());}
 @Override public CapabilityView view(){return CapabilityFactories.view(type(),directions());}
 @Override public CapabilityOperation prepare(CapabilityRequest request){throw new UnsupportedOperationException("Use the EOTP typed recipe requirement");}
}
