package dev.mmcrextra.mixin;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.KeyCounter;
import appeng.api.stacks.GenericStack;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.PatternInterfaceCraftingMachine;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import dev.mmcrextra.pattern.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=PatternInterfaceCraftingMachine.class,remap=false)
public abstract class BufferedCraftingMixin {
 @Shadow @Final private PatternInterfaceBlockEntity host;
 @Shadow static boolean validInputs(IPatternDetails d,KeyCounter[] k,Level l){throw new AssertionError();}
 @Shadow static List<MachineOutput> outputs(List<GenericStack> s){throw new AssertionError();}
 @Unique private boolean extra$eligible(IPatternDetails pattern, KeyCounter[] unit) {
  if (!(host.getLevel() instanceof ServerLevel level) || !level.getServer().isSameThread()
          || !host.acceptingHostedInputs() || !validInputs(pattern,unit,level)) return false;
  return SensorAdmission.canBuffer(host.hostedControllers(), outputs(pattern.getOutputs()));
 }
 @Inject(method="pushPattern",at=@At("HEAD"),cancellable=true)
 private void enqueue(IPatternDetails p,KeyCounter[] inputs,Direction dir,CallbackInfoReturnable<Boolean> ci){
  if(!(host.kind() instanceof ExtraPatternKind k)||!k.buffered())return;
  var q=((BufferedHost)(Object)host).extraQueue();if(q.replaying())return;
  ci.setReturnValue(q.canOffer(host) && extra$eligible(p, inputs) && q.offer(host,p,inputs));
 }

 @Inject(method="suggestPatternCopies",at=@At("HEAD"),cancellable=true)
 private void extra$bufferSingleSubmission(IPatternDetails details, KeyCounter[] unit, long max,
         CallbackInfoReturnable<Long> ci) {
    if(host.kind() instanceof ExtraPatternKind kind && kind.buffered()) {
        if (max <= 0 || !((BufferedHost)(Object)host).extraQueue().canOffer(host)) ci.setReturnValue(0L);
        // Otherwise keep the native, pattern-aware sizing result. One pushed batch is one FIFO entry.
    }
 }
 @Inject(method="suggestPatternCopies",at=@At("RETURN"),cancellable=true)
 private void extra$occupiedLane(IPatternDetails details, KeyCounter[] unit, long max, CallbackInfoReturnable<Long> ci) {
  if (max > 0 && ci.getReturnValue() == 0L && host.kind() instanceof ExtraPatternKind kind && kind.buffered()
       && ((BufferedHost)(Object)host).extraQueue().canOffer(host) && extra$eligible(details, unit)) ci.setReturnValue(1L);
 }
}
