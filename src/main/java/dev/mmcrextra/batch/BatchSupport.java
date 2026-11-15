package dev.mmcrextra.batch;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import cn.howxu.mmcr.internal.runtime.ComponentRuntime;
import cn.howxu.mmcr.api.machine.Machine;
import cn.howxu.mmcr.api.recipe.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import java.util.ArrayList;
public final class BatchSupport {
 private static final ThreadLocal<Boolean> READING_BASE=ThreadLocal.withInitial(()->false);
 public static boolean readingBase(){return READING_BASE.get();}
 public static int maxTime(ComponentRuntime runtime){int time=0;for(var c:runtime.components())if(c.getContainer() instanceof BatchHatch h&&!h.isRemoved())time=Math.max(time,h.maxTime());return time;}
 public static long base(ComponentRuntime runtime,Machine machine){boolean prior=READING_BASE.get();READING_BASE.set(true);try{return runtime.maxParallelism(machine);}finally{READING_BASE.set(prior);}}
 public static double theoretical(MachineRecipe recipe,ComponentRuntime runtime){var mods=new ArrayList<RecipeModifier>(recipe.modifiers());mods.addAll(MachineModifier.recipeModifiers(runtime.modifierList()));return IntegrationTypeHelper.applyDuration(mods,recipe.getRecipeTotalTickTime());}
 public static EffectiveRecipe limits(MachineControllerBlockEntity host,EffectiveRecipe value){
  var components=host.componentRuntime();int time=maxTime(components);if(time<=0)return value;
  var machine=host.currentStructureSnapshot().machine();if(machine==null)return value;
  int factor=BatchMath.factor(theoretical(value.source(),components),time);long max=BatchMath.multiply(base(components,machine),factor);
  return new EffectiveRecipe(value.source(),value.requirements(),value.outputs(),value.duration(),max,value.factoryThreadLimit(),value.recipeThreadLimit(),true,value.structureVersion(),value.capabilityVersion(),value.modifierVersion(),value.stateVersion());
 }
 public static int duration(MachineControllerBlockEntity host,MachineRecipe recipe,int original,long actual){
  var c=host.componentRuntime();int time=maxTime(c);var m=host.currentStructureSnapshot().machine();if(time<=0||m==null)return original;
  double theoretical=theoretical(recipe,c);if(original!=Math.max(1,Math.round(theoretical)))theoretical=original;int factor=BatchMath.factor(theoretical,time);
  if(factor<=1||actual<=base(c,m))return original;
  return BatchMath.duration(theoretical,actual,base(c,m),factor);
 }
}
