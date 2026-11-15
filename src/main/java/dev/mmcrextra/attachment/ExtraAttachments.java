package dev.mmcrextra.attachment;
import cn.howxu.mmcr.api.machine.*;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import cn.howxu.mmcr.internal.block.MachineControllerBlock;
import com.google.gson.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import java.util.*;
/** KubeJS-facing declarations. No sample machine or recipe is registered by the mod. */
public final class ExtraAttachments {
 public record Definition(String id,BlockArray pattern,Set<String> requires,Set<String> conflicts,List<MachineModifier> modifiers){}
 public record Selection(BlockArray pattern,Set<String> active,List<Definition> definitions){}
 private static volatile Map<ResourceLocation,List<Definition>> definitions=Map.of();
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
  AttachmentGraph.validate(requirements,conflicts);var all=new HashMap<>(definitions);if(next.isEmpty())all.remove(id);else all.put(id,List.copyOf(next));definitions=Map.copyOf(all);
 }
 public static void clear(String machine){replace(machine,"[]");}
 private static Set<String> strings(JsonObject o,String key){var out=new LinkedHashSet<String>();if(o.has(key))for(var v:o.getAsJsonArray(key))out.add(v.getAsString());return Set.copyOf(out);}
 private static BlockPredicate predicate(String id){
  if(id.startsWith("#"))return new BlockPredicate.OfTag(TagKey.create(net.minecraft.core.registries.Registries.BLOCK,ResourceLocation.parse(id.substring(1))));
  var name=ResourceLocation.parse(id);if(!BuiltInRegistries.BLOCK.containsKey(name))throw new IllegalArgumentException("Unknown attachment block "+name);
  return new BlockPredicate.OfBlock(BuiltInRegistries.BLOCK.get(name));
 }
 public static boolean has(ResourceLocation id){return definitions.containsKey(id);}
 public static Selection select(MachineControllerBlockEntity controller,Machine machine,BlockArray base,Direction facing,Direction roll){
  var list=definitions.get(machine.registryName());if(list==null||controller.getLevel()==null)return new Selection(base,Set.of(),List.of());
  var registration=MachineDefinitions.getRegistration(machine.registryName());if(registration==null||!registration.allowModifiers())list=list.stream().map(d->new Definition(d.id,d.pattern,d.requires,d.conflicts,List.of())).toList();
  var matches=new TreeSet<String>();var patterns=new HashMap<String,BlockArray>();var deps=new HashMap<String,Set<String>>();var conflicts=new HashMap<String,Set<String>>();
  for(var d:list){deps.put(d.id,d.requires);conflicts.put(d.id,d.conflicts);var rotated=BlockArrayCache.get(d.pattern,facing,roll);
   // Main/ancestor overlap is inherited rather than requiring old blocks under an upgrade.
   var unique=new LinkedHashMap<>(rotated.pattern());base.pattern().keySet().forEach(unique::remove);
   for(String dep:d.requires)for(var parent:list)if(parent.id.equals(dep))BlockArrayCache.get(parent.pattern,facing,roll).pattern().keySet().forEach(unique::remove);
   var probe=new BlockArray(unique);patterns.put(d.id,rotated);
   boolean loaded=unique.keySet().stream().allMatch(p->controller.getLevel().hasChunkAt(controller.getBlockPos().offset(p)));
   if(loaded&&!unique.isEmpty()&&StructureMatcher.matchesRotated(probe,controller.getLevel(),controller.getBlockPos()))matches.add(d.id);
  }
  var active=AttachmentGraph.resolve(matches,deps,conflicts);var merged=new LinkedHashMap<>(base.pattern());var tags=new LinkedHashMap<>(base.tagsByPosition());
  for(var d:list)if(active.contains(d.id)){var pattern=patterns.get(d.id);pattern.pattern().forEach(merged::putIfAbsent);pattern.tagsByPosition().forEach(tags::putIfAbsent);}
  var result=new BlockArray(merged,tags,base.symbolsByPosition());return new Selection(result.equals(base)?base:result,active,list);
 }
 public static Set<String> active(MachineControllerBlockEntity host){return host instanceof AttachmentHost h?h.extraActiveAttachments():Set.of();}
 public static CompiledMachinePattern compiled(CompiledMachinePattern old,BlockArray pattern,Direction facing){
  if(old==null)return null;
  var rotated=new EnumMap<Direction,BlockArray>(Direction.class);rotated.putAll(old.rotatedPatterns());rotated.put(facing,pattern);
  Machine view=new Machine(){public ResourceLocation registryName(){return old.machine().registryName();}public BlockArray pattern(){return pattern;}public MachineControllerSpec controller(){return old.machine().controller();}};
  var scanned=MachinePatternCompiler.compile(view);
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
