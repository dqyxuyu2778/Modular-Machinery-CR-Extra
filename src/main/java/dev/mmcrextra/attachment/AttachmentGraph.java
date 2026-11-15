package dev.mmcrextra.attachment;
import java.util.*;
/** Deterministic dependency/conflict resolution; conflicts disable both sides. */
public final class AttachmentGraph {
 private AttachmentGraph(){}
 public static Set<String> resolve(Set<String> matched,Map<String,Set<String>> requires,Map<String,Set<String>> conflicts){
  var enabled=new TreeSet<String>();enabled.add("main");boolean changed;
  do{changed=false;for(String id:new TreeSet<>(matched))if(!enabled.contains(id)&&enabled.containsAll(requires.getOrDefault(id,Set.of())))changed|=enabled.add(id);}while(changed);
  var disabled=new HashSet<String>();for(String id:enabled)for(String other:conflicts.getOrDefault(id,Set.of()))if(enabled.contains(other)){disabled.add(id);if(!other.equals("main"))disabled.add(other);}
  enabled.removeAll(disabled);
  do{changed=false;for(String id:List.copyOf(enabled))if(!id.equals("main")&&!enabled.containsAll(requires.getOrDefault(id,Set.of())))changed|=enabled.remove(id);}while(changed);
  enabled.remove("main");return Collections.unmodifiableSet(enabled);
 }
 public static void validate(Map<String,Set<String>> requires,Map<String,Set<String>> conflicts){
  for(String id:requires.keySet()){if(id.isBlank()||id.equals("main"))throw new IllegalArgumentException("Reserved/empty attachment ID");
   for(String dep:requires.get(id))if(!dep.equals("main")&&!requires.containsKey(dep))throw new IllegalArgumentException("Unknown attachment dependency: "+dep);
   for(String c:conflicts.getOrDefault(id,Set.of()))if(!c.equals("main")&&!requires.containsKey(c))throw new IllegalArgumentException("Unknown attachment conflict: "+c);
  }
  if(resolve(requires.keySet(),requires,Map.of()).size()!=requires.size())throw new IllegalArgumentException("Cyclic attachment dependency");
 }
}
