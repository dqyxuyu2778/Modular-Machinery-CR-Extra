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
 @Unique private long extra$revision;
 @Unique private int extra$phase;
 @Unique private void extra$reset() {
  extra$matcher=null;extra$base=null;extra$selection=null;extra$active=Set.of();
  extra$compiled=null;extra$compiledSource=null;extra$compiledPattern=null;extra$compiledFacing=null;
 }
 @Unique private ExtraAttachments.Selection extra$selection;
 @Unique private CompiledMachinePattern extra$compiled,extra$compiledSource;
 @Unique private BlockArray extra$compiledPattern;
 public Set<String> extraActiveAttachments() {
  if (extra$active.isEmpty()) return extra$active;
  var host = (MachineControllerBlockEntity)(Object)this;
  if (host.isRemoved()) return Set.of();
  var structure = host.currentStructureSnapshot();
  return structure.formed() && structure.structureAreaLoaded() && structure.machine() != null
          && extra$matcher != null && extra$matcher.current(structure.machine().registryName())
          && extra$selection != null && structure.pattern() == extra$selection.pattern()
          ? extra$active : Set.of();
 }
 // 0.2.6 performs the stateful scan first. Keep its roll and counts; add only active positions.
 @WrapMethod(method="validateAndFormMachine")
 private boolean extra$expand(Machine candidate, Direction facing, @Coerce Object handle,
       Map<net.minecraft.world.level.block.Block, Long> counts, Operation<Boolean> original) {
  var host=(MachineControllerBlockEntity)(Object)this;
  extra$revision = ExtraAttachments.revision();
  if (!ExtraAttachments.has(candidate.registryName())) {
   if(extra$matcher!=null)extra$reset();
   return original.call(candidate,facing,handle,counts);
  }
  if (extra$matcher == null) extra$matcher = new ExtraAttachments.Matcher();
  var level = host.getLevel();
  extra$phase = ExtraAttachments.phase(host.getBlockPos(), level == null ? 0 : level.dimension().location().hashCode());
  var stage=(dev.mmcrextra.attachment.CandidateView)handle;
  extra$base=stage.extra$pattern();
  extra$selection = extra$matcher.select(host, candidate, extra$base, facing, stage.extra$rollFacing());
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
  // A renamed attachment can have the exact same geometry. MMCR otherwise reuses
  // the old modifiers because its formation identity compares patterns by value.
  if (!extra$active.isEmpty() && !extra$active.equals(extra$selection.active())
          && !extra$matcher.additions().isEmpty()) {
   var previous = host.currentStructureSnapshot();
   if (previous.formed() && previous.machine() != null
           && previous.machine().registryName().equals(candidate.registryName())
           && expanded.equals(previous.pattern()))
    host.handleStructureBlockChanged(extra$matcher.additions().getFirst());
  }
  var totals=new LinkedHashMap<>(counts);
  // The selection just checked every required chunk. Only additions need live block counts.
  if (level != null) for (var pos : extra$matcher.additions())
   totals.merge(level.getBlockState(pos).getBlock(), 1L, Long::sum);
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
  if (extra$matcher == null || allowedIds.isEmpty()) return;
  Map<String,List<MachineModifier>> mods = null;
  for (var id : extra$matcher.modifierIds()) {
   if (!allowedIds.contains(id)) continue;
   var registered = cn.howxu.mmcr.api.recipe.modifier.ModifierRegistry.get(id);
   if (registered == null || ci.getReturnValue().containsKey(id.toString())) continue;
   if (mods == null) mods = new LinkedHashMap<>(ci.getReturnValue());
   mods.putIfAbsent(id.toString(), registered.modifiers());
  }
  if (mods != null) ci.setReturnValue(mods);
 }

 // tickStructure is deadline-driven in 0.2.6. A modulo check there can miss a phase forever.
 // serverTick is invoked even for idle controllers, before the native local-work early return.
 @Inject(method="serverTick()V", at=@At("HEAD"), require=1, allow=1)
 private void extra$refresh(CallbackInfo ci) {
  long revision = ExtraAttachments.revision();
  boolean changed = revision != extra$revision;
  if (extra$matcher == null && !changed) return;
  var host = (MachineControllerBlockEntity)(Object)this;
  if (host.isRemoved() || !(host.getLevel() instanceof ServerLevel level)
          || !level.tickRateManager().runsNormally()) return;
  extra$revision = revision;
  var s = host.currentStructureSnapshot();
  if (s.machine() == null || !s.formed()) {
   if (extra$matcher != null) extra$reset();
   return;
  }
  if (changed) {
   var id = s.machine().registryName();
   if (extra$matcher == null ? ExtraAttachments.has(id) : !extra$matcher.current(id)) {
    // Retain the last formed names for comparison only. The public view rejects
    // an obsolete catalog immediately, and select() rebuilds against its replacement.
    if (!ExtraAttachments.has(id)) extra$reset();
    if (!s.dirty()) host.requestImmediateStructureCheck();
    return;
   }
  }
  // Dirty and rotated structures go through the unconditional formation hook above.
  if (extra$matcher == null || s.dirty() || !s.structureAreaLoaded() || s.facing() == null
          || Math.floorMod(level.getGameTime(), 20) != extra$phase) return;
  var next = extra$matcher.select(host, s.machine(), extra$base, s.facing(), s.rollFacing());
  if (next != extra$selection) host.requestImmediateStructureCheck();
 }
}
