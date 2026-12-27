package dev.mmcrextra.attachment;
import java.util.*;
/** Deterministic dependency/conflict resolution; conflicts disable both sides. */
public final class AttachmentGraph {
 private AttachmentGraph(){}
 public static Set<String> resolve(Set<String> matched,Map<String,Set<String>> requires,Map<String,Set<String>> conflicts){
  var ordered = new TreeSet<>(matched);
  var enabled=new TreeSet<String>();enabled.add("main");boolean changed;
  do{changed=false;for(String id:ordered)if(!enabled.contains(id)&&enabled.containsAll(requires.getOrDefault(id,Set.of())))changed|=enabled.add(id);}while(changed);
  var disabled=new HashSet<String>();for(String id:enabled)for(String other:conflicts.getOrDefault(id,Set.of()))if(enabled.contains(other)){disabled.add(id);if(!other.equals("main"))disabled.add(other);}
  enabled.removeAll(disabled);
  do{changed=false;for(String id:List.copyOf(enabled))if(!id.equals("main")&&!enabled.containsAll(requires.getOrDefault(id,Set.of())))changed|=enabled.remove(id);}while(changed);
  enabled.remove("main");return Collections.unmodifiableSet(enabled);
 }
 /** Immutable masks for the validated, bounded KubeJS declaration order. */
 static final class Compiled {
  private final long[] dependencies, conflicts;
  private final long conflictsWithMain;

  Compiled(Map<String,Set<String>> requires, Map<String,Set<String>> excludes) {
   if (requires.size() > Long.SIZE) throw new IllegalArgumentException("At most 64 attachments per machine");
   var indexes = new HashMap<String,Integer>();
   for (var name : requires.keySet()) indexes.put(name, indexes.size());
   dependencies = new long[indexes.size()];
   conflicts = new long[indexes.size()];
   long main = 0;
   for (var name : requires.keySet()) {
    int i = indexes.get(name);
    for (var parent : requires.get(name))
     if (!parent.equals("main")) dependencies[i] |= 1L << indexes.get(parent);
    for (var other : excludes.getOrDefault(name, Set.of())) {
     if (other.equals("main")) main |= 1L << i;
     else conflicts[i] |= 1L << indexes.get(other);
    }
   }
   conflictsWithMain = main;
   // Transitive closure once per reload, including dependencies declared out of order.
   for (int via = 0; via < dependencies.length; via++)
    for (int i = 0; i < dependencies.length; i++)
     if ((dependencies[i] & (1L << via)) != 0) dependencies[i] |= dependencies[via];
  }

  long supported(long mask) {
   long result = mask;
   for (long rest = mask; rest != 0; rest &= rest - 1) {
    int i = Long.numberOfTrailingZeros(rest);
    if ((dependencies[i] & mask) != dependencies[i]) result &= ~(1L << i);
   }
   return result;
  }

  long resolve(long matched) {
   long active = supported(matched);
   long disabled = conflictsWithMain;
   // Resolve all conflicts against the same pre-conflict set, then remove dependents.
   for (long rest = active; rest != 0; rest &= rest - 1) {
    int i = Long.numberOfTrailingZeros(rest);
    long other = active & conflicts[i];
    if (other != 0) disabled |= other | (1L << i);
   }
   return (active & disabled) == 0 ? active : supported(active & ~disabled);
  }
 }

 public static void validate(Map<String,Set<String>> requires,Map<String,Set<String>> conflicts){
  for(String id:requires.keySet()){if(id.isBlank()||id.equals("main"))throw new IllegalArgumentException("Reserved/empty attachment ID");
   for(String dep:requires.get(id))if(!dep.equals("main")&&!requires.containsKey(dep))throw new IllegalArgumentException("Unknown attachment dependency: "+dep);
   for(String c:conflicts.getOrDefault(id,Set.of()))if(!c.equals("main")&&!requires.containsKey(c))throw new IllegalArgumentException("Unknown attachment conflict: "+c);
  }
  if(resolve(requires.keySet(),requires,Map.of()).size()!=requires.size())throw new IllegalArgumentException("Cyclic attachment dependency");
 }
}
