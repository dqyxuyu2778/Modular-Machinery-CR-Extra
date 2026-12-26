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
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.HostedPatternInventory;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import net.minecraft.server.level.ServerLevel;
/** CPU material ownership is transferred without callbacks. Only native MMCR starts consume it. */
public final class BufferedPatternQueue {
 // Native admissions run on the server, after pending controller updates have settled.
 private static final Set<PatternInterfaceBlockEntity> READY =
         Collections.newSetFromMap(new IdentityHashMap<>());
 private static int recipeGeneration;
 private static final int RETRY_TICKS = 20, HANDOFF_BUDGET = 4;
 private int seenGeneration;
 private long retryAt = Long.MIN_VALUE;
 private long revision = Long.MIN_VALUE;
 private long hostedRevision = Long.MIN_VALUE;
 private boolean hasRetired;

 public static void reloaded() { recipeGeneration++; }
 public static void clearScheduled() { READY.clear(); }
 public void wake() { retryAt = Long.MIN_VALUE; }

 public static void schedule(PatternInterfaceBlockEntity host) {
  if (!(host.getLevel() instanceof ServerLevel level) || host.isRemoved()) return;
  var queue = ((BufferedHost)(Object)host).extraQueue();
  if (queue.requests.isEmpty() || queue.opaque != null || queue.replaying || !host.hostedOnline()) return;
  long now = level.getGameTime();
  if (queue.retryAt > now && queue.seenGeneration == recipeGeneration) {
   if (queue.refunding || queue.revision == readiness(host, level)) return;
  }
  READY.add(host);
 }

 private static long readiness(PatternInterfaceBlockEntity host, ServerLevel level) {
  long hash = host.hostedPatterns().revision();
  for (var position : host.linkedControllerPositions()) {
   if (level.hasChunkAt(position) && level.getBlockEntity(position) instanceof MachineControllerBlockEntity c) {
    hash = hash * 31L + c.resourceAvailabilityEpoch();
    hash = hash * 31L + c.componentRuntime().stateVersion();
    hash = hash * 31L + (c.currentStructureSnapshot().formed() ? 1 : 0);
   }
  }
  return hash;
 }

 public static void afterServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
  if (READY.isEmpty()) return;
  var hosts = List.copyOf(READY);
  READY.clear();
  for (var host : hosts) {
   if (host.getLevel() instanceof ServerLevel world && world.getServer()==event.getServer()
        && !host.isRemoved() && world.hasChunkAt(host.getBlockPos()) && world.getBlockEntity(host.getBlockPos())==host)
    ((BufferedHost)(Object)host).extraQueue().tick(host);
  }
 }

 public static final int LIMIT=64,KEY_LIMIT=256;
 public static final String SAVE="mmcr_extra_buffer";
 private final Deque<Request> requests=new ArrayDeque<>();
 private boolean replaying,refunding;
 private CompoundTag opaque;
 private record Request(AEItemKey pattern,KeyCounter[] inputs){}
 public int size(){return requests.size()+(opaque==null?0:1);}
 public boolean replaying(){return replaying;}
 public boolean refunding(){return refunding;}
 public boolean unreadable(){return opaque!=null;}
 public boolean canOffer(PatternInterfaceBlockEntity host) {
  if (replaying || refunding || opaque != null || requests.size() >= LIMIT || !host.acceptingHostedInputs()) return false;
  var nativeQueue = host.hostedPatterns();
  if (hostedRevision != nativeQueue.revision()) {
   hostedRevision = nativeQueue.revision();
   hasRetired = !nativeQueue.isEmpty() && nativeQueue.groups().stream()
       .anyMatch(g -> g.gate() == HostedPatternInventory.Gate.REFUND);
  }
  return !hasRetired;
 }
 public boolean offer(PatternInterfaceBlockEntity host,IPatternDetails pattern,KeyCounter[] inputs){
  if(!canOffer(host) || inputs.length>KEY_LIMIT)return false;
  // Reject non-round-trippable batch wrappers. These ports advertise native processing patterns only.
  var decoded=PatternDetailsHelper.decodePattern(pattern.getDefinition(),host.getLevel());
  if(decoded==null||!decoded.getOutputs().equals(pattern.getOutputs())||decoded.getInputs().length!=inputs.length)return false;
  int keys=0;var copy=new KeyCounter[inputs.length];
  for(int i=0;i<inputs.length;i++){copy[i]=new KeyCounter();for(var e:inputs[i]){if(e.getLongValue()<=0||++keys>KEY_LIMIT)return false;copy[i].add(e.getKey(),e.getLongValue());}}
  if (keys == 0) return false;
  if(requests.isEmpty())wake();
  requests.addLast(new Request(pattern.getDefinition(),copy));
  for(var holder:inputs)holder.clear();
  host.setChanged();return true;
 }
 /** The button targets this II port only. Mirrors and other controllers keep their own orders. */
 public void requestRefund(PatternInterfaceBlockEntity host) {
  if (replaying || !(host.getLevel() instanceof ServerLevel) || host.isRemoved()) return;
  refunding = !requests.isEmpty();
  wake();
  host.setChanged();
  host.markLocalHostedRefund();
  host.tryLocalHostedRefund();
  schedule(host);
 }

 public void tick(PatternInterfaceBlockEntity host) {
  if (!(host.getLevel() instanceof ServerLevel level) || host.isRemoved() || replaying || opaque != null
      || requests.isEmpty() || !host.hostedOnline()) return;
  replaying = true;
  seenGeneration = recipeGeneration;
  retryAt = level.getGameTime() + RETRY_TICKS;
  try {
   for (int i=0; i<HANDOFF_BUDGET && !requests.isEmpty() && host.hostedOnline(); ++i) {
    var request = requests.getFirst();
    if (refunding) {
     refund(host, request);
     if (requests.peekFirst() == request) break; // Full or partial return buffer.
    } else {
     if (!host.hostedPatterns().canAccept(request.pattern)) break;
     var pattern = PatternDetailsHelper.decodePattern(request.pattern, level);
     if (pattern == null) break; // Retain an undecodable head for manual refund.
     // MMCR clears the counters before notifying its listeners. The serializer skips such heads.
     boolean accepted = host.craftingMachine().pushPattern(pattern, request.inputs, Direction.UP);
     if (!accepted && !empty(request)) break;
     requests.removeFirst();
     host.setChanged();
    }
    if (i+1 == HANDOFF_BUDGET) wake();
   }
  } finally {
   replaying = false;
   if (requests.isEmpty()) refunding = false;
   else revision = readiness(host, level);
  }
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
  wake();hostedRevision=Long.MIN_VALUE;requests.clear();opaque=null;refunding=false;if(!source.contains(SAVE,Tag.TAG_COMPOUND))return;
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
   requests.addAll(decoded);refunding=!requests.isEmpty()&&root.getBoolean("refund");opaque=null;
  }catch(RuntimeException e){requests.clear();} // Preserve the original bytes if a key addon is unavailable.
 }
}
