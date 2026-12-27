package dev.mmcrextra.mixin;

import dev.mmcrextra.botania.PortalPools;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import velrondevs.botania.common.block.block_entity.AlfheimPortalBlockEntity;

@Mixin(value = AlfheimPortalBlockEntity.class, remap = false)
abstract class RevivedPortalPoolsMixin {
    @Shadow private boolean closeNow;
    // The OFF branch resets ticksOpen and returns before the final return instruction.
    @Inject(method="commonTick",at=@At("RETURN"))
    private static void mmcrExtra$observe(Level level,BlockPos pos,net.minecraft.world.level.block.state.BlockState state,
            AlfheimPortalBlockEntity core,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        dev.mmcrextra.botania.PortalIndex.observe(level,pos,core);
    }
    @Inject(method = "isValidPylonPosition", at = @At("RETURN"), cancellable = true)
    private void mmcrExtra$allowOutputPool(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && PortalPools.servedByPort(((AlfheimPortalBlockEntity)(Object)this).getLevel(), pos))
            result.setReturnValue(true);
    }
    @Inject(method = "consumeMana", at = @At("HEAD"), cancellable = true)
    private void mmcrExtra$portPayment(List<BlockPos> crystals, int cost, boolean opening, CallbackInfoReturnable<Boolean> result) {
        Level level = ((AlfheimPortalBlockEntity)(Object)this).getLevel();
        if (level == null || level.isClientSide || !PortalPools.mixed(level, crystals)) return;
        boolean paid = PortalPools.debit(level, crystals, cost);
        if (!paid && (opening || crystals.size() < 2)) closeNow = true;
        result.setReturnValue(paid);
    }
}
