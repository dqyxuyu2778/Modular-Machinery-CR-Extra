package dev.mmcrextra.integration;
import dev.mmcrextra.MissionContent;
import cn.howxu.mmcr.api.capability.CapabilitySnapshot;
import cn.howxu.mmcr.internal.tile.IOPortBlockEntity;
import cn.howxu.mmcr.util.IOType;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
import cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact;
/** Common MMCR hatch. Optional mod types must never appear in this class's API. */
public class CorePortEntity extends IOPortBlockEntity {
 public final CorePortKind portKind;
 private final CapabilitySnapshot snapshot;
 public final dev.mmcrextra.integration.apotheosis.ApotheosisStats.Probe enchanting;
 public static final int MARK_SLOTS=9;
 private final Map<ResourceLocation,Integer> slots=new HashMap<>();
 private Set<ResourceLocation> biomes=Set.of();
 protected double radiation;
 private int ticks;
 public SpellControl casting=SpellControl.NONE;
 public CorePortEntity(BlockPos p,BlockState s,CorePortKind kind){super(MissionContent.PORT_ENTITIES.get(kind).get(),p,s);portKind=kind;
  enchanting=kind.enchantingSensor()?new dev.mmcrextra.integration.apotheosis.ApotheosisStats.Probe(this):null;
  snapshot=new CapabilitySnapshot(List.of(new CorePortCapability(this)));}
 @Override public cn.howxu.mmcr.internal.multiblock.ComponentClaimPolicy claimPolicy(){return portKind.enchantingSensor()?cn.howxu.mmcr.internal.multiblock.ComponentClaimPolicy.EXCLUSIVE:super.claimPolicy();}
 @Override public boolean supportsInputIsolation(){return portKind!=CorePortKind.LUMEN_INPUT&&!portKind.output&&(portKind.family().equals("essentia")||portKind.family().equals("lumen"));}
 @Override public IOType ioType(){return portKind.ioType();}
 @Override public CorePortKind kind(){return portKind;}
 @Override public CapabilitySnapshot capabilitySnapshot(){return snapshot;}
 public void setOwner(Player p){}
 public void saveChanges(){setChanged();}
 public Direction facing(){return getBlockState().getValue(CorePortBlock.FACING);}
 public boolean supportsMark(){return portKind.me&&!portKind.output;}
 public String details(){return portKind==CorePortKind.BIOME_SENSOR?Integer.toString(biomes.size()):portKind.family().equals("spell")?casting.spellId():"";}
 public long storedAmount(){return portKind.family().equals("spell")?casting.remaining():portKind==CorePortKind.RADIATION_SENSOR?(long)radiation:0;}
 public String status(){return casting.remaining()>0?"casting":portKind==CorePortKind.RADIATION_SENSOR?"radiation:"+radiation:"ready";}
 public long capacity(){return 0;}
 public boolean acceptsResource(ResourceLocation id){return false;}
 public long amount(ResourceLocation id){return 0;}
 public long move(ResourceLocation id,long amount,boolean insert,boolean simulate){return 0;}
 public int slot(ResourceLocation key){return slots.computeIfAbsent(key,id->slots.size()+1);}
 public boolean hasBiome(ResourceLocation id){return biomes.contains(id);}
 public double radiation(){return radiation;}
 private long signalVersion;
 private static int reloadGeneration;
 private int seenGeneration;

 public static void invalidateReadings() {
  BiomeSamples.reset();
  reloadGeneration++;
 }

 /** Native availability diffs compare facts at the end of a transaction, not per wallet callback. */
 public Map<ResourceLocation, Fact> availability(ResourceLocation family) {
  long amount = storedAmount();
  return Map.of(family, new Fact(amount, signalVersion, -amount + (portKind.output ? signalVersion : 0)));
 }
 protected final Fact signalFact() { return new Fact(0, signalVersion, signalVersion); }
 protected final void signalChanged() {
  if (!(level instanceof ServerLevel) || isRemoved()) return;
  ++signalVersion;
  notifyStorageChanged();
 }
 protected void changed() { notifyStorageChanged(); }

 public void refreshSensors() {
  if (level instanceof ServerLevel world && portKind == CorePortKind.BIOME_SENSOR) {
   var current = BiomeSamples.read(world, worldPosition);
   if (!current.equals(biomes)) { biomes = current; signalChanged(); }
  }
 }

 // Let IOPortBlockEntity own link maintenance and auto-IO. Keep native sub-mod tick rates.
 @Override protected void tick() {
  super.tick();
  if (seenGeneration != reloadGeneration) {
   seenGeneration = reloadGeneration;
   refreshSensors();
   signalChanged();
  }
  tickCore();
 }
 public void tickCore() {
  if (!(level instanceof ServerLevel)) return;
  if (casting != SpellControl.NONE) {
   int before = casting.remaining();
   casting.tick();
   if (before > 0 && casting.remaining() == 0) signalChanged();
  }
  switch (portKind) {
   case BIOME_SENSOR, RADIATION_SENSOR, SPIRITUS_INPUT, APOTHEOSIS_SENSOR, ENTROPY_SENSOR, SOUL_ENERGY_INPUT -> {
    if (ticks++ % 20 == 0) refreshSensors();
   }
   default -> {} // Storage listeners and the grid already report real changes.
  }
 }
 @Override public void setRemoved(){casting.cancel();super.setRemoved();}
 @Override public void onChunkUnloaded(){casting.cancel();super.onChunkUnloaded();}
 public void openMenu(Player player){if(player instanceof net.minecraft.server.level.ServerPlayer p)p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,who)->new dev.mmcrextra.menu.PortMenu(id,inv,this),getBlockState().getBlock().getName()),worldPosition);}
 public List<net.minecraft.network.chat.Component> displayLines(){
  if(portKind==CorePortKind.BIOME_SENSOR){
   var lines=new ArrayList<net.minecraft.network.chat.Component>();lines.add(net.minecraft.network.chat.Component.translatable("gui.mmcr_extra.biome_count",biomes.size()));
   biomes.stream().sorted().forEach(id->lines.add(BiomeNames.name(id).copy().withStyle(s->s.withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,BiomeNames.name(id).copy().append("\n"+id))))));
   return List.copyOf(lines);
  }
  return PortReadings.lines(portKind.family(),details(),storedAmount(),radiation());}
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r){super.saveAdditional(tag,r);tag.putInt("CastLock",casting.remaining());}
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){super.loadAdditional(tag,r);casting.restoreLock(Math.clamp(tag.getInt("CastLock"),0,72000));}
}
