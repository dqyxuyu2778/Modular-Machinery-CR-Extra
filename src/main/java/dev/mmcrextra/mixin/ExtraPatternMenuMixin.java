package dev.mmcrextra.mixin;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.AE2MenuTypes;
import cn.howxu.mmcr.internal.port.IOPortKind;
import net.minecraft.world.inventory.MenuType;
import dev.mmcrextra.pattern.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=AE2MenuTypes.class,remap=false)
public abstract class ExtraPatternMenuMixin {
 @Inject(method="typeFor",at=@At("HEAD"),cancellable=true)
 private static void extraMenu(IOPortKind kind,CallbackInfoReturnable<MenuType<?>> ci){if(kind instanceof ExtraPatternKind)ci.setReturnValue(PatternExpansion.MENU.get());}
}
