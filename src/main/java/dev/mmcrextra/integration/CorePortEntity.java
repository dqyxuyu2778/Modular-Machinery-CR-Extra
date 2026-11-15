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
/** Common MMCR hatch. Optional mod types must never appear in this class's API. */
public class CorePortEntity extends IOPortBlockEntity {
 public final CorePortKind portKind;
 private final CapabilitySnapshot snapshot;
 public static final int MARK_SLOTS=9;
 private final Map<ResourceLocation,Integer> slots=new HashMap<>();
 private Set<ResourceLocation> biomes=Set.of();
 protected double radiation;
 private int ticks;
 public SpellControl casting=SpellControl.NONE;
 public CorePortEntity(BlockPos p,BlockState s,CorePortKind kind){super(MissionContent.PORT_ENTITIES.get(kind).get(),p,s);portKind=kind;snapshot=new CapabilitySnapshot(List.of(new CorePortCapability(this)));}
 @Override public cn.howxu.mmcr.internal.multiblock.ComponentClaimPolicy claimPolicy(){return portKind==CorePortKind.APOTHEOSIS_SENSOR?cn.howxu.mmcr.internal.multiblock.ComponentClaimPolicy.EXCLUSIVE:super.claimPolicy();}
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
 public void refreshSensors(){if(level instanceof ServerLevel l&&portKind==CorePortKind.BIOME_SENSOR){var found=new HashSet<ResourceLocation>();for(var section:l.getChunkAt(worldPosition).getSections())section.getBiomes().getAll(h->h.unwrapKey().ifPresent(k->found.add(k.location())));biomes=Set.copyOf(found);}}
 protected void changed(){notifyStorageChanged();notifyControllerOfInputChange();}
 public void tickCore(){if(level==null||level.isClientSide)return;casting.tick();if(++ticks%20==0){refreshSensors();notifyControllerOfInputChange();}}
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
