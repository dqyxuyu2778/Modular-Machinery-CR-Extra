package dev.mmcrextra.mixin;
import cn.howxu.mmcr.internal.tile.IOPortBlockEntity;
import cn.howxu.mmcr.internal.port.IOPortKind;
import net.minecraft.world.level.block.entity.BlockEntityType;
import dev.mmcrextra.pattern.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=IOPortBlockEntity.class,remap=false)
public abstract class ExtraPatternTypeMixin {
 @Inject(method="typeForKind",at=@At("HEAD"),cancellable=true)
 private static void extraType(IOPortKind kind,CallbackInfoReturnable<BlockEntityType<?>> ci){if(kind instanceof ExtraPatternKind k)ci.setReturnValue(PatternExpansion.TYPES.get(k).get());}
}
