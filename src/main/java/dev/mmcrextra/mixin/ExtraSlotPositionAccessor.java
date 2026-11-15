package dev.mmcrextra.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(net.minecraft.world.inventory.Slot.class)
public interface ExtraSlotPositionAccessor {
 @Mutable @Accessor("x") void extraX(int value);
 @Mutable @Accessor("y") void extraY(int value);
}
