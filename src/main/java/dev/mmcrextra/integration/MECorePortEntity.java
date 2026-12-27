package dev.mmcrextra.integration;
import appeng.api.config.Actionable;
import dev.mmcrextra.integration.me.InterfaceReservations;
import dev.mmcrextra.integration.me.ResourceKeys;
import net.minecraft.resources.ResourceLocation;
import cn.howxu.mmcr.api.capability.plan.PlanningReservations;
import cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact;
import appeng.api.stacks.*;
import appeng.helpers.InterfaceLogic;
import appeng.helpers.InterfaceLogicHost;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.menu.*;
import appeng.menu.locator.MenuHostLocator;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.AE2MenuTypes;
import dev.mmcrextra.MissionContent;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
/** The real AE interface owns stock planning, ticking, storage and amount editing. */
public class MECorePortEntity extends CorePortEntity implements appeng.me.helpers.IGridConnectedBlockEntity, InterfaceLogicHost, CorePortCapability.Slotted {
 private final InterfaceLogic logic;
 private appeng.api.networking.IManagedGridNode node;
 private CompoundTag nodeData=new CompoundTag();
 private boolean destroyed, wasOnline, releasing;
 private final GenericStackInv legacyConfig=new GenericStackInv(null,MARK_SLOTS);

 public MECorePortEntity(BlockPos pos,BlockState state,CorePortKind kind){
  super(pos,state,kind);
  node=appeng.api.networking.GridHelper.createManagedNode(this,new appeng.api.networking.IGridNodeListener<MECorePortEntity>(){
   public void onSaveChanges(MECorePortEntity b,appeng.api.networking.IGridNode n){b.setChanged();}
   public void onGridChanged(MECorePortEntity b,appeng.api.networking.IGridNode n){b.networkChanged();}
   public void onStateChanged(MECorePortEntity b,appeng.api.networking.IGridNode n,State state){b.networkStateChanged();}
  }).setInWorldNode(true).setFlags(appeng.api.networking.GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(2);

  logic=new InterfaceLogic(getMainNode(),this,appeng.core.definitions.AEBlocks.INTERFACE.asItem());
  ((dev.mmcrextra.mixin.CoreInventoryFilterAccessor)logic.getConfig()).eotp$filter((slot,key)->supportsMark()&&acceptsKey(key));
  // Preserve the native storage filter and additionally constrain the resource family.
  var storage=logic.getStorage();
  var nativeFilter=storage.getFilter();
  ((dev.mmcrextra.mixin.CoreInventoryFilterAccessor)storage).eotp$filter(
          (slot,key)->acceptsKey(key)&&(nativeFilter==null||nativeFilter.isAllowed(slot,key)));
  for(var type:AEKeyTypes.getAll()){logic.getConfig().setCapacity(type,slotCapacity());logic.getStorage().setCapacity(type,slotCapacity());}
 }
 public long slotCapacity(){return portKind.family().equals("essentia")?256:1_048_576;}
 @Override public long capacity(){return slotCapacity()*MARK_SLOTS;}
 @Override public InterfaceLogic getInterfaceLogic(){return logic;}
 @Override public BlockEntity getBlockEntity(){return this;}
 @Override public ItemStack getMainMenuIcon(){return new ItemStack(getBlockState().getBlock());}
 @Override public void openMenu(Player p,MenuHostLocator locator){MenuOpener.open(supportsMark()?AE2MenuTypes.INTERFACE:dev.mmcrextra.integration.me.MERegistration.OUTPUT_MENU.get(),p,locator);}
 @Override public void returnToMainMenu(Player p,ISubMenu sub){MenuOpener.returnTo(supportsMark()?AE2MenuTypes.INTERFACE:dev.mmcrextra.integration.me.MERegistration.OUTPUT_MENU.get(),p,sub.getLocator());}
 @Override public void saveChanges(){changed();}
 public void networkChanged(){if(logic!=null&&getMainNode().getGrid()!=null)logic.gridChanged();}
 public void networkStateChanged() {
  if (logic == null || node == null || destroyed) return;
  if (node.hasGridBooted()) logic.notifyNeighbors();
  boolean active = node.isActive();
  if (wasOnline != active) {
   wasOnline = active;
   signalChanged();
  }
 }
 public GenericStackInv markConfig(){return logic==null?legacyConfig:logic.getConfig();}
 public void mark(AEKey key){if(supportsMark()&&(key==null||acceptsKey(key)))markConfig().setStack(0,key==null?null:new GenericStack(key,slotCapacity()));}
 public List<GenericStack> storedStacks(){if(logic==null)return java.util.List.<GenericStack>of();var out=new ArrayList<GenericStack>();for(int i=0;i<logic.getStorage().size();i++){var stack=logic.getStorage().getStack(i);if(stack!=null)out.add(stack);}return out;}
 @Override public long storedAmount() {
  if (logic == null) return 0;
  var storage = logic.getStorage();
  long total = 0;
  for (int slot = 0; slot < storage.size(); slot++) total += storage.getAmount(slot);
  return total;
 }

 @Override public long slottedAvailable(ResourceLocation id, boolean insert, PlanningReservations plan) {
  return logic == null ? 0 : InterfaceReservations.available(logic.getStorage(),
          ResourceKeys.key(portKind.family(), id), insert, plan);
 }
 @Override public boolean reserveSlots(ResourceLocation id, long amount, boolean insert, PlanningReservations plan) {
  return logic != null && InterfaceReservations.reserve(logic.getStorage(),
          ResourceKeys.key(portKind.family(), id), amount, insert, plan);
 }
 @Override public Map<ResourceLocation, Fact> availability(ResourceLocation family) {
  if (logic == null) return Map.of();
  var storage = logic.getStorage();
  var facts = new HashMap<ResourceLocation, Fact>();
  for (int slot = 0; slot < storage.size(); slot++) {
   var key = storage.getKey(slot);
   if (key == null) continue;
   long n = facts.getOrDefault(key.getId(), Fact.EMPTY).quantity() + storage.getAmount(slot);
   facts.put(key.getId(), new Fact(n, 0, -n));
  }
  facts.put(family, signalFact());
  return facts;
 }
 public long amount(AEKey key){return logic==null?0:logic.getStorage().extract(key,Long.MAX_VALUE,Actionable.SIMULATE,null);}
 public long move(AEKey key,long n,boolean insert,boolean simulate){if(logic==null)return 0;if(n<=0||!acceptsKey(key))return 0;var action=simulate?Actionable.SIMULATE:Actionable.MODULATE;return insert?logic.getStorage().insert(key,n,action,null):logic.getStorage().extract(key,n,action,null);}
 @Override public String details(){return storedStacks().stream().map(s->s.what().getDisplayName().getString()+": "+s.amount()).collect(java.util.stream.Collectors.joining("; "));}
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);if(node.isReady())node.saveToNBT(nodeData);tag.put("ME",nodeData.copy());var nativeTag=new CompoundTag();logic.writeToNBT(nativeTag,registries);tag.put("NativeInterface",nativeTag);}
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){super.loadAdditional(tag,registries);nodeData=tag.getCompound("ME").copy();node.loadFromNBT(nodeData);legacyConfig.readFromChildTag(tag,"StockConfig",registries);if(tag.contains("NativeInterface")){logic.readFromNBT(tag.getCompound("NativeInterface"),registries);}else{for(int i=0;i<MARK_SLOTS;i++)logic.getConfig().setStack(i,legacyConfig.getStack(i));for(var stack:dev.mmcrextra.integration.me.LegacyME.read(this,tag,registries))logic.getStorage().insert(stack.what(),stack.amount(),Actionable.MODULATE,null);}}

 public appeng.api.networking.IManagedGridNode getMainNode(){return node;}
 public appeng.api.networking.IGridNode getGridNode(Direction d){return node.getNode();}
 public appeng.api.networking.IGridNode getActionableNode(){return node.getNode();}
 public appeng.api.util.AECableType getCableConnectionType(Direction d){return appeng.api.util.AECableType.SMART;}
 @Override public void setOwner(Player p){node.setOwningPlayer(p);}
 @Override public void onLoad(){super.onLoad();destroyed=false;appeng.api.networking.GridHelper.onFirstTick(this,b->{if(!b.isRemoved()&&!b.node.isReady())b.node.create(b.level,b.worldPosition);});}
 // IOPortBlock can call dropContents() and then onBlockRemoved() for one explosion.
 // Release only on actual server-side replacement, never on node destruction or chunk unload.
 @Override public void onBlockRemoved(){
  if(level==null||level.isClientSide()||releasing)return;
  releasing=true;
  try{
   super.onBlockRemoved();
   var drops=new ArrayList<ItemStack>();
   logic.addDrops(drops);
   logic.clearContent();
   for(var stack:drops)net.minecraft.world.level.block.Block.popResource(level,worldPosition,stack);
  }finally{releasing=false;}
 }
 private void destroyNode(){if(!destroyed){node.saveToNBT(nodeData);node.destroy();destroyed=true;}}
 @Override public void setRemoved(){destroyNode();super.setRemoved();}
 @Override public void onChunkUnloaded(){destroyNode();super.onChunkUnloaded();}
 @Override public void openMenu(Player p){openMenu(p,appeng.menu.locator.MenuLocators.forBlockEntity(this));}
 public boolean acceptsKey(AEKey key){return dev.mmcrextra.integration.me.ResourceKeys.matches(portKind.family(),key);}
 public AEKey markedKey(){return markConfig().getKey(0);}
 @Override public boolean acceptsResource(net.minecraft.resources.ResourceLocation id){return dev.mmcrextra.integration.me.ResourceKeys.key(portKind.family(),id)!=null;}
 @Override public long amount(net.minecraft.resources.ResourceLocation id){var key=dev.mmcrextra.integration.me.ResourceKeys.key(portKind.family(),id);return key==null?0:amount(key);}
 @Override public long move(net.minecraft.resources.ResourceLocation id,long n,boolean insert,boolean simulate){var key=dev.mmcrextra.integration.me.ResourceKeys.key(portKind.family(),id);return key==null?0:move(key,n,insert,simulate);}
 @Override public String status(){return node.isActive()?"ready":"offline";}
}
