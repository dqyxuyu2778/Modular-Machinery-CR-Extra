package dev.mmcrextra.mixin;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import dev.mmcrextra.pattern.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=PatternInterfaceBlockEntity.class,remap=false)
public abstract class BufferedPatternEntityMixin implements BufferedHost {
 @Unique private final BufferedPatternQueue extra$queue=new BufferedPatternQueue();
 public BufferedPatternQueue extraQueue(){return extra$queue;}
 @Inject(method="saveAdditional",at=@At("TAIL")) private void save(CompoundTag t,HolderLookup.Provider r,CallbackInfo ci){extra$queue.write(t,r);}
 @Inject(method="loadAdditional",at=@At("TAIL")) private void load(CompoundTag t,HolderLookup.Provider r,CallbackInfo ci){extra$queue.read(t,r);}
 @Inject(method="collectImplicitComponents",at=@At("TAIL")) private void carrier(DataComponentMap.Builder b,CallbackInfo ci){
  var h=(PatternInterfaceBlockEntity)(Object)this;if(extra$queue.size()==0||h.getLevel()==null)return;
  var old=b.build().get(DataComponents.BLOCK_ENTITY_DATA);var tag=old==null?new CompoundTag():old.copyTag();
  extra$queue.write(tag,h.getLevel().registryAccess());tag.putString("id",net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(h.getType()).toString());
  b.set(DataComponents.BLOCK_ENTITY_DATA,CustomData.of(tag));
 }
}
