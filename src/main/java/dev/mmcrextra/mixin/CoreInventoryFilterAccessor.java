package dev.mmcrextra.mixin;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.api.storage.AEKeySlotFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
/** AE2 exposes getFilter() publicly. Setting a predicate on an existing inventory is protected. */
@Mixin(GenericStackInv.class)
public interface CoreInventoryFilterAccessor {
 @Accessor("filter") void eotp$filter(AEKeySlotFilter filter);
}
