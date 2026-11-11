package dev.mmcrextra.integration.me;
import appeng.api.stacks.*;
import java.util.*;
public final class LegacyME {
 public static List<GenericStack> read(dev.mmcrextra.integration.MECorePortEntity port,net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider r){
  var result=new ArrayList<GenericStack>();
  if(port.portKind.family().equals("essentia"))return LegacyEssentia.read(port,tag,r);
  var inv=new appeng.helpers.externalstorage.GenericStackInv(null,9);inv.readFromChildTag(tag,"LumenStorage",r);for(int i=0;i<inv.size();i++)if(inv.getStack(i)!=null)result.add(inv.getStack(i));
  if(!tag.contains("StockConfig")&&tag.contains("Mark")){var key=AEKey.fromTagGeneric(r,tag.getCompound("Mark"));if(key!=null&&port.acceptsKey(key)){port.markConfig().setStack(0,new GenericStack(key,port.slotCapacity()));if(tag.getLong("LumenAmount")>0)result.add(new GenericStack(key,Math.clamp(tag.getLong("LumenAmount"),0,1048576)));}}
  return result;
 }
}
