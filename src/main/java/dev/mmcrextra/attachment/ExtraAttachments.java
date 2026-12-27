package dev.mmcrextra.attachment;
import cn.howxu.mmcr.api.machine.*;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.google.gson.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import java.util.*;
/** KubeJS-facing declarations. No sample machine or recipe is registered by the mod. */
public final class ExtraAttachments {
 public record Definition(String id,BlockArray pattern,Set<String> requires,Set<String> conflicts,List<MachineModifier> modifiers){}
 public record Selection(BlockArray pattern,Set<String> active,List<Definition> definitions){}
 private record Catalog(List<Definition> definitions, AttachmentGraph.Compiled graph) {}
 private static volatile Map<ResourceLocation,Catalog> definitions = Map.of();
 private static volatile long revision;
 public static long revision() { return revision; }

 public static int phase(BlockPos origin, int dimensionHash) {
  return Math.floorMod(net.minecraft.util.Mth.murmurHash3Mixer(origin.hashCode() ^ dimensionHash), 20);
 }
 public static synchronized void replace(String machineId,String json){
  var id=ResourceLocation.parse(machineId);var array=JsonParser.parseString(json).getAsJsonArray();if(array.size()>64)throw new IllegalArgumentException("At most 64 attachments per machine");
  var next=new ArrayList<Definition>();var requirements=new LinkedHashMap<String,Set<String>>();var conflicts=new LinkedHashMap<String,Set<String>>();
  for(var raw:array){var object=raw.getAsJsonObject();String name=object.get("id").getAsString();
   var blocks=new LinkedHashMap<BlockPos,BlockPredicate>();var tags=new LinkedHashMap<BlockPos,List<String>>();
   for(var entry:object.getAsJsonArray("blocks")){var b=entry.getAsJsonObject();var pos=new BlockPos(b.get("x").getAsInt(),b.get("y").getAsInt(),b.get("z").getAsInt());
    if(Math.abs((long)pos.getX())>128||Math.abs((long)pos.getY())>128||Math.abs((long)pos.getZ())>128)throw new IllegalArgumentException("Attachment offset exceeds 128 blocks");
    var values=new ArrayList<BlockPredicate>();var names=b.getAsJsonArray("any_of");if(names==null)values.add(predicate(b.get("block").getAsString()));else for(var n:names)values.add(predicate(n.getAsString()));
    if(values.isEmpty()||blocks.putIfAbsent(pos,values.size()==1?values.getFirst():new BlockPredicate.AnyOf(values))!=null)throw new IllegalArgumentException("Duplicate/empty attachment position");
    tags.put(pos,List.copyOf(strings(b,"tags")));
   }
   if(blocks.isEmpty()||blocks.size()>4096)throw new IllegalArgumentException("Attachment must have 1..4096 positions");
   var req=strings(object,"requires");var con=strings(object,"conflicts");if(requirements.putIfAbsent(name,req)!=null)throw new IllegalArgumentException("Duplicate attachment: "+name);conflicts.put(name,con);
   var mods=new ArrayList<MachineModifier>();if(object.has("modifiers"))for(var m:object.getAsJsonArray("modifiers")){var v=m.getAsJsonObject();mods.add(MachineModifier.numeric(v.get("target").getAsString(),v.has("scope")?v.get("scope").getAsString():"input",v.get("value").getAsDouble(),v.get("operation").getAsString(),false));}
   next.add(new Definition(name,new BlockArray(blocks,tags),req,con,List.copyOf(mods)));
  }
  AttachmentGraph.validate(requirements, conflicts);
  var all = new HashMap<>(definitions);
  if (next.isEmpty()) {
   if (all.remove(id) == null) return;
  } else all.put(id, new Catalog(List.copyOf(next), new AttachmentGraph.Compiled(requirements, conflicts)));
  definitions = Map.copyOf(all);
  revision++;
 }
 public static void clear(String machine){replace(machine,"[]");}
 private static Set<String> strings(JsonObject o,String key){var out=new LinkedHashSet<String>();if(o.has(key))for(var v:o.getAsJsonArray(key))out.add(v.getAsString());return Set.copyOf(out);}
 private static BlockPredicate predicate(String id){
  if(id.startsWith("#"))return new BlockPredicate.OfTag(TagKey.create(net.minecraft.core.registries.Registries.BLOCK,ResourceLocation.parse(id.substring(1))));
  var name=ResourceLocation.parse(id);if(!BuiltInRegistries.BLOCK.containsKey(name))throw new IllegalArgumentException("Unknown attachment block "+name);
  return new BlockPredicate.OfBlock(BuiltInRegistries.BLOCK.get(name));
 }
 public static boolean has(ResourceLocation id){return definitions.containsKey(id);}
 /** Owned by one controller. Stores only declarations and offsets. World state is always read live. */
 public static final class Matcher {
  private record Probe(BlockArray rotated, BlockArray check) {}
  private record ChunkCheck(BlockPos position, long probes) {}
  private BlockArray base;
  private BlockPos origin;
  private Direction facing, roll;
  private Catalog declared;
  private List<Probe> probes;
  private List<ChunkCheck> chunks;
  private List<BlockPos> additions = List.of();
  private List<ResourceLocation> modifierIds = List.of();
  private Selection last;
  private long nonempty, lastMask, lastActive;

  public boolean current(ResourceLocation machine) {
   return declared != null && declared == definitions.get(machine);
  }

  /** Immutable world positions of the actual expansion, excluding base and shared cells. */
  public List<BlockPos> additions() { return additions; }
  public List<ResourceLocation> modifierIds() { return modifierIds; }

  // One representative position per touched chunk, after rotation and translation.
  // Never remember whether a chunk is loaded or whether its blocks currently match.
  static List<BlockPos> chunkChecks(BlockPos origin, Set<BlockPos> offsets) {
   var checks = new LinkedHashMap<Long, BlockPos>();
   for (var offset : offsets) {
    var world = origin.offset(offset);
    checks.putIfAbsent(ChunkPos.asLong(world), world.immutable());
   }
   return List.copyOf(checks.values());
  }

  boolean prepare(ResourceLocation machine, BlockArray base, Direction facing, Direction roll, BlockPos origin) {
   var current = definitions.get(machine);
   if (current == null) return false;
   if (current == declared && base == this.base && facing == this.facing && roll == this.roll
           && origin.equals(this.origin)) return true;

   this.base = base;
   this.origin = origin.immutable();
   this.facing = facing;
   this.roll = roll;
   declared = current;
   last = null;
   additions = List.of();
   modifierIds = List.of();
   nonempty = 0;
   var patterns = new LinkedHashMap<String,BlockArray>();
   for (var d : current.definitions) patterns.put(d.id, BlockArrayCache.get(d.pattern, facing, roll));
   probes = new ArrayList<>(current.definitions.size());
   var checks = new LinkedHashMap<Long, ChunkCheck>();
   for (var d : current.definitions) {
    var rotated = patterns.get(d.id);
    var unique = new LinkedHashMap<>(rotated.pattern());
    unique.keySet().removeAll(base.pattern().keySet());
    for (String dependency : d.requires) {
     var parent = patterns.get(dependency);
     if (parent != null) unique.keySet().removeAll(parent.pattern().keySet());
    }
    long bit = 1L << probes.size();
    probes.add(new Probe(rotated, new BlockArray(unique)));
    if (unique.isEmpty()) continue;
    nonempty |= bit;
    for (var pos : chunkChecks(origin, unique.keySet())) {
     long key = ChunkPos.asLong(pos);
     var prior = checks.get(key);
     checks.put(key, new ChunkCheck(pos, prior == null ? bit : prior.probes | bit));
    }
   }
   chunks = List.copyOf(checks.values());
   return true;
  }

  // One live presence check per touched chunk across all probes. No world state is cached.
  long available(java.util.function.Predicate<BlockPos> loaded) {
   long candidates = nonempty;
   for (int i = 0; i < chunks.size() && candidates != 0; i++) {
    var chunk = chunks.get(i);
    if ((candidates & chunk.probes) != 0 && !loaded.test(chunk.position)) candidates &= ~chunk.probes;
   }
   return declared.graph.supported(candidates);
  }

  public Selection select(MachineControllerBlockEntity host, Machine machine, BlockArray base,
                          Direction facing, Direction roll) {
   var level = host.getLevel();
   if (level == null || !prepare(machine.registryName(), base, facing, roll, host.getBlockPos()))
    return new Selection(base, Set.of(), List.of());
   long mask = 0;
   // A visible FULL ticket alone need not have a ready chunk. Never let a probe wait for one.
   long ready = available(pos -> level.hasChunkAt(pos)
           && level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null);
   for (long rest = ready; rest != 0; rest &= rest - 1) {
    int i = Long.numberOfTrailingZeros(rest);
    if (StructureMatcher.matchesRotated(probes.get(i).check, level, origin)) mask |= 1L << i;
   }
   return selected(mask);
  }

  Selection selected(long mask) {
   if (last != null && lastMask == mask) return last;
   long enabled = declared.graph.resolve(mask);
   lastMask = mask;
   if (last != null && lastActive == enabled) return last;
   lastActive = enabled;
   if (enabled == 0) {
    additions = List.of();
    modifierIds = List.of();
    return last = new Selection(base, Set.of(), declared.definitions);
   }

   var names = new TreeSet<String>();
   var merged = new LinkedHashMap<>(base.pattern());
   var tags = new LinkedHashMap<>(base.tagsByPosition());
   var added = new ArrayList<BlockPos>();
   // Lowest set bit first preserves declaration order, including overlaps and tags.
   for (long rest = enabled; rest != 0; rest &= rest - 1) {
    int i = Long.numberOfTrailingZeros(rest);
    names.add(declared.definitions.get(i).id);
    var rotated = probes.get(i).rotated;
    rotated.pattern().forEach((offset, predicate) -> {
     if (merged.putIfAbsent(offset, predicate) == null) added.add(origin.offset(offset).immutable());
    });
    rotated.tagsByPosition().forEach(tags::putIfAbsent);
   }
   additions = List.copyOf(added);
   var ids = new ArrayList<ResourceLocation>(names.size());
   for (var name : names) {
    var id = ResourceLocation.tryParse("mmcr_extra:attachment/" + name);
    if (id != null) ids.add(id);
   }
   modifierIds = List.copyOf(ids);
   return last = new Selection(new BlockArray(merged, tags, base.symbolsByPosition()),
           Collections.unmodifiableSet(names), declared.definitions);
  }
 }
 public static Set<String> active(MachineControllerBlockEntity host){return host instanceof AttachmentHost h?h.extraActiveAttachments():Set.of();}
 public static CompiledMachinePattern compiled(CompiledMachinePattern old,BlockArray pattern,Direction facing){
  if(old==null)return null;
  var rotated=new EnumMap<Direction,BlockArray>(Direction.class);rotated.putAll(old.rotatedPatterns());rotated.put(facing,pattern);
  Machine view=new Machine(){public ResourceLocation registryName(){return old.machine().registryName();}public BlockArray pattern(){return pattern;}public MachineControllerSpec controller(){return old.machine().controller();}};
  // Merged patterns are controller-local. A supplied cache prevents adding each transient
  // combination to MMCR's global BlockArrayCache.
  var scanned = MachinePatternCompiler.compileStages(view, Map.of()).getFirst();
  var bounds=with(old.boundingBoxes(),facing,scanned.boundingBox(Direction.SOUTH));
  return new CompiledMachinePattern(old.machine(),old.stageNumber(),rotated,bounds,
   with(old.componentPositions(),facing,scanned.componentPositions(Direction.SOUTH)),
   with(old.portPositions(),facing,scanned.portPositions(Direction.SOUTH)),
   with(old.couplerPositions(),facing,scanned.couplerPositions().getOrDefault(Direction.SOUTH,List.of())),
   with(old.interfacePositions(),facing,scanned.interfacePositions().getOrDefault(Direction.SOUTH,List.of())),
   with(old.networkInterfacePositions(),facing,scanned.networkInterfacePositions().getOrDefault(Direction.SOUTH,List.of())),
   old.dynamicPatterns(),old.modifierReplacements(),old.stateSensitive());
 }
 private static <T> Map<Direction,T> with(Map<Direction,T> original,Direction facing,T value){var result=new EnumMap<Direction,T>(Direction.class);result.putAll(original);result.put(facing,value);return result;}
}
