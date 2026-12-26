package dev.mmcrextra.mixin;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import cn.howxu.mmcr.api.machine.*;
import cn.howxu.mmcr.api.machine.modifier.MachineModifier;
import cn.howxu.mmcr.api.recipe.modifier.SingleBlockModifierReplacement;
import dev.mmcrextra.attachment.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.*;
@Mixin(value=MachineControllerBlockEntity.class,remap=false)
public abstract class AttachmentControllerMixin implements AttachmentHost {
 @Unique private Set<String> extra$active=Set.of();
 @Unique private BlockArray extra$base;
 @Unique private ExtraAttachments.Matcher extra$matcher;
 @Unique private void extra$reset() {
  extra$matcher=null;extra$base=null;extra$selection=null;extra$active=Set.of();
  extra$compiled=null;extra$compiledSource=null;extra$compiledPattern=null;extra$compiledFacing=null;
 }
 @Unique private ExtraAttachments.Selection extra$selection;
 @Unique private CompiledMachinePattern extra$compiled,extra$compiledSource;
 @Unique private BlockArray extra$compiledPattern;
 public Set<String> extraActiveAttachments(){return extra$active;}
 // 0.2.6 performs the stateful scan first. Keep its roll and counts; add only active positions.
 @WrapMethod(method="validateAndFormMachine")
 private boolean extra$expand(Machine candidate, Direction facing, @Coerce Object handle,
       Map<net.minecraft.world.level.block.Block, Long> counts, Operation<Boolean> original) {
  var host=(MachineControllerBlockEntity)(Object)this;
  if (!ExtraAttachments.has(candidate.registryName())) {
   if(extra$matcher!=null)extra$reset();
   return original.call(candidate,facing,handle,counts);
  }
  if(extra$matcher==null)extra$matcher=new ExtraAttachments.Matcher();
  var stage=(dev.mmcrextra.attachment.CandidateView)handle;
  extra$base=stage.extra$pattern();
  var next=extra$matcher.select(host,candidate,extra$base,facing,stage.extra$rollFacing());
  extra$selection=next;
  var expanded=extra$selection.pattern();
  var compiled=stage.extra$compiled();
  if(extra$compiledSource!=compiled || extra$compiledPattern!=expanded || extra$compiledFacing!=facing) {
    extra$compiledSource=compiled;extra$compiledPattern=expanded;extra$compiledFacing=facing;
    extra$compiled=expanded==extra$base?compiled:ExtraAttachments.compiled(compiled,expanded,facing);
  }
  if(expanded==extra$base){
   extra$active=Set.of();
   return original.call(candidate,facing,handle,counts);
  }
  var totals=new LinkedHashMap<>(counts);
  if (host.getLevel()!=null) for (var p:expanded.pattern().keySet()) {
   if(!extra$base.pattern().containsKey(p))
     totals.merge(host.getLevel().getBlockState(host.getBlockPos().offset(p)).getBlock(),1L,Long::sum);
  }
  boolean formed=original.call(candidate,facing,handle,Map.copyOf(totals));
  extra$active=formed?extra$selection.active():Set.of();
  return formed;
 }
 @Unique private Direction extra$compiledFacing;
 @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="validateAndFormMachine",require=1,
    at=@At(value="INVOKE",target="Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity$CandidatePattern;pattern()Lcn/howxu/mmcr/api/machine/BlockArray;"))
 private BlockArray extra$pattern(BlockArray value) {
  return extra$selection==null ? value : extra$selection.pattern();
 }
 @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="validateAndFormMachine",require=1,
    at=@At(value="INVOKE",target="Lcn/howxu/mmcr/internal/tile/MachineControllerBlockEntity$CandidatePattern;compiled()Lcn/howxu/mmcr/api/machine/CompiledMachinePattern;"))
 private CompiledMachinePattern extra$compiled(CompiledMachinePattern value) {
  return extra$selection==null ? value : extra$compiled;
 }
 @Inject(method="collectFoundModifiers",at=@At("RETURN"),cancellable=true)
 private void extra$modifiers(Map<BlockPos,List<SingleBlockModifierReplacement>> replacements,Set<net.minecraft.resources.ResourceLocation> allowedIds,CallbackInfoReturnable<Map<String,List<MachineModifier>>> ci){
  if(extra$selection==null||extra$selection.active().isEmpty())return;var mods=new LinkedHashMap<>(ci.getReturnValue());
  for (String name : extra$selection.active()) {
   var id = net.minecraft.resources.ResourceLocation.tryParse("mmcr_extra:attachment/" + name);
   if (id == null || !allowedIds.contains(id)) continue;
   var registered = cn.howxu.mmcr.api.recipe.modifier.ModifierRegistry.get(id);
   if (registered != null) mods.putIfAbsent(id.toString(), registered.modifiers());
  }
  ci.setReturnValue(mods);
 }
 @Inject(method="tickStructure",at=@At("HEAD"))
 private void extra$refresh(ServerLevel level,BlockPos pos,CallbackInfo ci){
  if(extra$matcher==null)return;
  var host=(MachineControllerBlockEntity)(Object)this;var s=host.currentStructureSnapshot();
  if(extra$base==null||s.machine()==null||!s.formed()){extra$reset();return;}
  if(level.getGameTime()%20!=0)return;
  var next=extra$matcher.select(host,s.machine(),extra$base,s.facing(),s.rollFacing());
  if(next!=extra$selection){extra$selection=next;host.requestImmediateStructureCheck();}
 }
}
