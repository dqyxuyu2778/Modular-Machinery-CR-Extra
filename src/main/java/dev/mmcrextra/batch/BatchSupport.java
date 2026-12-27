package dev.mmcrextra.batch;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import cn.howxu.mmcr.internal.runtime.ComponentRuntime;
import cn.howxu.mmcr.api.machine.Machine;
import cn.howxu.mmcr.api.machine.definition.RecipeStartContext.ExecutionSnapshot;
import cn.howxu.mmcr.api.recipe.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import java.util.ArrayList;
public final class BatchSupport {
 private static final ThreadLocal<Boolean> READING_BASE=new ThreadLocal<>();
 public static boolean readingBase(){return Boolean.TRUE.equals(READING_BASE.get());}
 public static int maxTime(ComponentRuntime runtime){
  return ((BatchIndex.Owner)(Object)runtime).extra$batchIndex().maximum();
 }
 /** Physical lanes can schedule consecutive work. The shared pool already covers every lane. */
 public static long window(long physical,boolean shared,long configured,boolean parallelizable,int time,boolean readingBase){
  if(shared)return parallelizable?Math.max(1L,configured):physical;
  return time>0&&!readingBase?BatchMath.multiply(physical,BatchMath.MAX_FACTOR):physical;
 }
 static long pricedMaximum(long resolved,long base,int factor){
  return Math.min(resolved, BatchMath.multiply(base,factor));
 }
 public static long base(ComponentRuntime runtime,Machine machine){boolean prior=readingBase();READING_BASE.set(true);try{return runtime.maxParallelism(machine);}finally{if(!prior)READING_BASE.remove();}}
 public static double theoretical(MachineRecipe recipe,ComponentRuntime runtime){var mods=new ArrayList<RecipeModifier>(recipe.modifiers());mods.addAll(MachineModifier.recipeModifiers(runtime.modifierList()));return IntegrationTypeHelper.applyDuration(mods,recipe.getRecipeTotalTickTime());}
 public static EffectiveRecipe limits(MachineControllerBlockEntity host,EffectiveRecipe value){
  if(!value.parallelized())return value;
  var components=host.componentRuntime();int time=maxTime(components);if(time<=0)return value;
  var machine=host.currentStructureSnapshot().machine();if(machine==null)return value;
  long physical=base(components,machine);
  if(value.parallelismLimit()<=physical)return value;
  int factor=BatchMath.factor(theoretical(value.source(),components),time);
  long max=pricedMaximum(value.parallelismLimit(),physical,factor);
  if(max==value.parallelismLimit())return value;
  return new EffectiveRecipe(value.source(),value.requirements(),value.outputs(),value.duration(),max,value.factoryThreadLimit(),value.recipeThreadLimit(),value.parallelized(),value.structureVersion(),value.capabilityVersion(),value.modifierVersion(),value.stateVersion());
 }
 /** Only a lengthened per-copy duration may need a second, tighter physical bound. */
 public static long afterStart(MachineControllerBlockEntity host, EffectiveRecipe baseRecipe, int actualTicks, long allowed) {
  if (allowed <= 1 || actualTicks <= baseRecipe.duration()) return allowed;
  var components = host.componentRuntime();
  int window = maxTime(components);
  if (window <= 0) return allowed;
  var machine = host.currentStructureSnapshot().machine();
  return machine == null ? allowed : pricedMaximum(allowed, base(components, machine), BatchMath.factor(actualTicks, window));
 }
 /** Failed prefetch attempts may retry with fewer copies using the same execution snapshot. */
 public static ExecutionSnapshot pricedExecution(ExecutionSnapshot value, int duration, boolean accepted) {
  return !accepted || duration == value.duration() ? value
          : new ExecutionSnapshot(duration, value.requirements(), value.outputs());
 }
 public static int duration(MachineControllerBlockEntity host,MachineRecipe recipe,int original,long actual){
  var c=host.componentRuntime();int time=maxTime(c);var m=host.currentStructureSnapshot().machine();if(time<=0||m==null)return original;
  double theoretical=theoretical(recipe,c);if(original!=Math.max(1,Math.round(theoretical)))theoretical=original;int factor=BatchMath.factor(theoretical,time);
  if(factor<=1)return original;
  long base=base(c,m);
  return actual<=base?original:BatchMath.duration(theoretical,actual,base,factor);
 }
}
