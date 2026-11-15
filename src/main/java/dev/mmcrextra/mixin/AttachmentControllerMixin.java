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
 @Unique private ExtraAttachments.Selection extra$selection;
 @Unique private CompiledMachinePattern extra$compiled,extra$compiledSource;
 @Unique private BlockArray extra$compiledPattern;
 public Set<String> extraActiveAttachments(){return extra$active;}
 @WrapMethod(method="validateAndFormMachine")
 private boolean extra$expand(Machine candidate,Direction facing,@Coerce Object candidatePattern,Machine validation,BlockArray pattern,CompiledMachinePattern compiled,Map<BlockPos,List<SingleBlockModifierReplacement>> replacements,Operation<Boolean> original){
  var host=(MachineControllerBlockEntity)(Object)this;
  if(!ExtraAttachments.has(candidate.registryName())){extra$base=null;extra$selection=null;extra$active=Set.of();return original.call(candidate,facing,candidatePattern,validation,pattern,compiled,replacements);}
  var roll=host.getBlockState().getValue(cn.howxu.mmcr.internal.block.MachineControllerBlock.ROLL_FACING);
  extra$base=pattern;var next=ExtraAttachments.select(host,candidate,pattern,facing,roll);if(!next.equals(extra$selection))extra$selection=next;
  var expanded=extra$selection.pattern();
  if(extra$compiledSource!=compiled||extra$compiledPattern!=expanded){extra$compiledSource=compiled;extra$compiledPattern=expanded;extra$compiled=expanded==pattern?compiled:ExtraAttachments.compiled(compiled,expanded,facing);}
  var selected=extra$compiled;
  boolean formed=original.call(candidate,facing,candidatePattern,validation,expanded,selected,replacements);
  extra$active=formed?extra$selection.active():Set.of();return formed;
 }
 @Inject(method="collectFoundModifiers",at=@At("RETURN"),cancellable=true)
 private void extra$modifiers(Map<BlockPos,List<SingleBlockModifierReplacement>> replacements,CallbackInfoReturnable<Map<String,List<MachineModifier>>> ci){
  if(extra$selection==null)return;var mods=new LinkedHashMap<>(ci.getReturnValue());
  for(var d:extra$selection.definitions())if(extra$selection.active().contains(d.id())&&!d.modifiers().isEmpty())mods.put("mmcr_extra:attachment/"+d.id(),d.modifiers());ci.setReturnValue(mods);
 }
 @Inject(method="tickStructure",at=@At("HEAD"))
 private void extra$refresh(ServerLevel level,BlockPos pos,CallbackInfo ci){
  var host=(MachineControllerBlockEntity)(Object)this;var s=host.currentStructureSnapshot();
  if(extra$base==null||s.machine()==null||!s.formed()){extra$active=Set.of();return;}
  if(level.getGameTime()%20!=0)return;
  var next=ExtraAttachments.select(host,s.machine(),extra$base,s.facing(),s.rollFacing());
  if(extra$selection==null||!next.equals(extra$selection)){extra$selection=next;host.requestImmediateStructureCheck();}
 }
}
