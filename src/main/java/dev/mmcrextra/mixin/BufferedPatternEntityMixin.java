package dev.mmcrextra.mixin;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import dev.mmcrextra.pattern.*;
import net.minecraft.core.HolderLookup;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.HostedPatternInventory;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.IActionSource;
import net.minecraft.core.component.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=PatternInterfaceBlockEntity.class,remap=false)
public abstract class BufferedPatternEntityMixin implements BufferedHost {
 @Unique private BufferedPatternQueue extra$queue;
 public BufferedPatternQueue extraQueue(){
  if(extra$queue==null)extra$queue=new BufferedPatternQueue();
  return extra$queue;
 }
 @Unique private boolean extra$buffered() {
  return ((PatternInterfaceBlockEntity)(Object)this).kind() instanceof ExtraPatternKind kind && kind.buffered();
 }
 @Inject(method={"onNetworkChanged","onNativeReturnInventoryDrained","onHostedChange"},at=@At("TAIL"))
 private void extra$wake(CallbackInfo ci){if(extra$queue!=null)extra$queue.wake();}
 @Inject(method="getUpdateTag",at=@At("RETURN"))
 private void extra$privateQueue(HolderLookup.Provider registries,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<CompoundTag> ci) {
  if (extra$queue!=null) ci.getReturnValue().remove(BufferedPatternQueue.SAVE);
 }
 // A type-II block carries unstarted materials. Do not refund them as well as copying them into
 // the item. The native ledger is marked REFUND in the carrier and settles when the block rejoins AE.
 @WrapOperation(method="dropContents",at=@At(value="INVOKE",target="Lcn/howxu/mmcr/compat/appliedenergistics2/loaded/storage/HostedPatternInventory;refund(Lappeng/api/storage/MEStorage;Lappeng/api/networking/security/IActionSource;Z)V"))
 private void extra$carryHosted(HostedPatternInventory inv, MEStorage storage, IActionSource source,
                               boolean dismantling, Operation<Void> original){
  if(!dismantling || !extra$buffered()) original.call(inv,storage,source,dismantling);
 }

 @Inject(method="saveAdditional",at=@At("TAIL")) private void save(CompoundTag t,HolderLookup.Provider r,CallbackInfo ci){if(extra$queue!=null)extra$queue.write(t,r);}
 @Inject(method="loadAdditional",at=@At("TAIL")) private void load(CompoundTag t,HolderLookup.Provider r,CallbackInfo ci){if(extra$buffered())extraQueue().read(t,r);}
 @Inject(method="collectImplicitComponents",at=@At("TAIL")) private void carrier(DataComponentMap.Builder b,CallbackInfo ci){
  var h=(PatternInterfaceBlockEntity)(Object)this;if(!extra$buffered()||h.getLevel()==null||h.getLevel().isClientSide()||(extraQueue().size()==0&&h.hostedPatterns().isEmpty()))return;
  var old=b.build().get(DataComponents.BLOCK_ENTITY_DATA);var tag=old==null?new CompoundTag():old.copyTag();
  extraQueue().write(tag,h.getLevel().registryAccess());
  if(!h.hostedPatterns().isEmpty()){
   h.hostedPatterns().write(tag,h.getLevel().registryAccess(),h.getLevel().getGameTime());
   for(var record:tag.getList(HostedPatternInventory.SAVE_KEY,net.minecraft.nbt.Tag.TAG_COMPOUND))
    ((CompoundTag)record).putString("gate", HostedPatternInventory.Gate.REFUND.name());
  }
  tag.putString("id",net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(h.getType()).toString());
  b.set(DataComponents.BLOCK_ENTITY_DATA,CustomData.of(tag));
 }
}
