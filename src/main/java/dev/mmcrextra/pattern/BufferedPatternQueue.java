package dev.mmcrextra.pattern;
import appeng.api.crafting.*;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.adapter.AE2NativeAdapters;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import java.util.*;
/** CPU material ownership is transferred without callbacks. Only native MMCR starts consume it. */
public final class BufferedPatternQueue {
 // Native async search proposals settle during controller ticks. Replay after all block entities,
 // when native reservation sees the settled state; only loaded type-II hosts with work enter this set.
 private static final Set<PatternInterfaceBlockEntity> READY=Collections.newSetFromMap(new IdentityHashMap<>());
 public static void schedule(PatternInterfaceBlockEntity host){if(host.getLevel()!=null&&!host.getLevel().isClientSide&&((BufferedHost)(Object)host).extraQueue().size()>0)READY.add(host);}
 public static void afterServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){var hosts=List.copyOf(READY);READY.clear();for(var host:hosts)((BufferedHost)(Object)host).extraQueue().tick(host);}
 public static final int LIMIT=64,KEY_LIMIT=256;
 public static final String SAVE="mmcr_extra_buffer";
 private final List<Request> requests=new ArrayList<>();
 private boolean replaying,refunding;
 private CompoundTag opaque;
 private record Request(AEItemKey pattern,KeyCounter[] inputs){}
 public int size(){return requests.size()+(opaque==null?0:1);}
 public boolean replaying(){return replaying;}
 public boolean offer(PatternInterfaceBlockEntity host,IPatternDetails pattern,KeyCounter[] inputs){
  if(replaying||refunding||opaque!=null||requests.size()>=LIMIT||!host.pendingPatterns().isEmpty())return false;
  // Reject non-round-trippable batch wrappers. These ports advertise native processing patterns only.
  var decoded=PatternDetailsHelper.decodePattern(pattern.getDefinition(),host.getLevel());
  if(decoded==null||!decoded.getOutputs().equals(pattern.getOutputs())||decoded.getInputs().length!=inputs.length)return false;
  int keys=0;var copy=new KeyCounter[inputs.length];
  for(int i=0;i<inputs.length;i++){copy[i]=new KeyCounter();for(var e:inputs[i]){if(e.getLongValue()<=0||++keys>KEY_LIMIT)return false;copy[i].add(e.getKey(),e.getLongValue());}}
  requests.add(new Request(pattern.getDefinition(),copy));
  for(var holder:inputs)holder.clear();
  host.setChanged();return true;
 }
 public void requestRefund(PatternInterfaceBlockEntity host){if(replaying)return;refunding=!requests.isEmpty();host.setChanged();tick(host);}
 public void tick(PatternInterfaceBlockEntity host){
  if(host.getLevel()==null||host.getLevel().isClientSide||host.isRemoved()||replaying||opaque!=null||requests.isEmpty())return;
  if(!host.getMainNode().isActive())return;
  if(!refunding&&host.getLevel().getGameTime()%5!=0)return;
  replaying=true;
  try{
   var request=requests.getFirst();
   if(refunding){refund(host,request);return;}
   var pattern=PatternDetailsHelper.decodePattern(request.pattern,host.getLevel());
   // A removed recipe or decoder retains the order for manual refund, never discards materials.
   if(pattern==null)return;
   boolean accepted=host.craftingMachine().pushPattern(pattern,request.inputs,Direction.UP);
   if(accepted||empty(request)){requests.removeFirst();host.setChanged();}
  }finally{replaying=false;if(requests.isEmpty())refunding=false;}
 }
 private static boolean empty(Request request){for(var slot:request.inputs)for(var e:slot)if(e.getLongValue()>0)return false;return true;}
 private void refund(PatternInterfaceBlockEntity host,Request request){
  var returns=host.getLogic().getReturnInv();
  var projected=AE2NativeAdapters.copyForSimulation(returns);
  var moved=new ArrayList<GenericStack>();var indexes=new ArrayList<Integer>();
  for(int i=0;i<request.inputs.length;i++)for(var e:request.inputs[i]){
   long n=projected.insert(e.getKey(),e.getLongValue(),Actionable.MODULATE,IActionSource.ofMachine(host));
   if(n>0){moved.add(new GenericStack(e.getKey(),n));indexes.add(i);}
  }
  if(moved.isEmpty())return;
  returns.beginBatch();
  try{
   // Publish new owners before the native inventory listener can save/re-enter.
   for(int i=0;i<moved.size();i++){var s=moved.get(i);request.inputs[indexes.get(i)].remove(s.what(),s.amount());}
   for(int i=0;i<returns.size();i++)returns.setStack(i,projected.getStack(i));
   if(empty(request))requests.removeFirst();
   host.setChanged();
  }finally{returns.endBatchSuppressed();}
  returns.onChange();host.saveChanges();
 }
 public void write(CompoundTag target,HolderLookup.Provider registries){
  if(opaque!=null){target.put(SAVE,opaque.copy());return;}
  if(requests.isEmpty())return;
  var root=new CompoundTag();root.putInt("version",1);root.putBoolean("refund",refunding);var list=new ListTag();
  for(var req:requests){
   // Empty holders during native commit have already moved to native pending returns/execution.
   if(empty(req))continue;
   var tag=new CompoundTag();tag.put("pattern",GenericStack.writeTag(registries,new GenericStack(req.pattern,1)));
   var slots=new ListTag();for(var holder:req.inputs){var entries=new ListTag();for(var e:holder)if(e.getLongValue()>0)entries.add(GenericStack.writeTag(registries,new GenericStack(e.getKey(),e.getLongValue())));slots.add(entries);}tag.put("inputs",slots);list.add(tag);
  }
  root.put("orders",list);target.put(SAVE,root);
 }
 public void read(CompoundTag source,HolderLookup.Provider registries){
  requests.clear();opaque=null;refunding=false;if(!source.contains(SAVE,Tag.TAG_COMPOUND))return;
  var root=source.getCompound(SAVE);opaque=root.copy();
  try{
   if(root.getInt("version")!=1||!root.contains("orders",Tag.TAG_LIST))return;
   var orders=(ListTag)root.get("orders");if(orders.size()>LIMIT||(!orders.isEmpty()&&orders.getElementType()!=Tag.TAG_COMPOUND))return;
   var decoded=new ArrayList<Request>();
   for(var raw:orders){var tag=(CompoundTag)raw;var def=GenericStack.readTag(registries,tag.getCompound("pattern"));if(def==null||!(def.what() instanceof AEItemKey key))return;
    if(!(tag.get("inputs") instanceof ListTag slots)||slots.isEmpty()||slots.size()>KEY_LIMIT||slots.getElementType()!=Tag.TAG_LIST)return;var holders=new KeyCounter[slots.size()];int keys=0;
    for(int i=0;i<holders.length;i++){holders[i]=new KeyCounter();for(var entry:(ListTag)slots.get(i)){if(!(entry instanceof CompoundTag c))return;var stack=GenericStack.readTag(registries,c);if(stack==null||stack.amount()<=0||++keys>KEY_LIMIT||holders[i].get(stack.what())!=0)return;holders[i].add(stack.what(),stack.amount());}}
    var r=new Request(key,holders);if(!empty(r))decoded.add(r);
   }
   requests.addAll(decoded);refunding=root.getBoolean("refund");opaque=null;
  }catch(RuntimeException e){requests.clear();} // Preserve the original bytes if a key addon is unavailable.
 }
}
