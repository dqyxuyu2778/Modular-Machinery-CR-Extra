package dev.mmcrextra.mixin;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.api.storage.AEKeySlotFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(GenericStackInv.class)
public interface CoreInventoryFilterAccessor {
 @Accessor("filter") AEKeySlotFilter eotp$getFilter();
 @Accessor("filter") void eotp$filter(AEKeySlotFilter filter);
}
