package dev.mmcrextra.mixin;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.KeyCounter;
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
 @Inject(method="pushPattern",at=@At("HEAD"),cancellable=true)
 private void enqueue(IPatternDetails p,KeyCounter[] inputs,Direction dir,CallbackInfoReturnable<Boolean> ci){
  if(!(host.kind() instanceof ExtraPatternKind k)||!k.buffered())return;
  var q=((BufferedHost)(Object)host).extraQueue();if(q.replaying())return;
  ci.setReturnValue(!host.isRemoved()&&host.getLevel()!=null&&!host.getLevel().isClientSide&&host.getMainNode().isActive()&&validInputs(p,inputs,host.getLevel())&&q.offer(host,p,inputs));
 }
}
