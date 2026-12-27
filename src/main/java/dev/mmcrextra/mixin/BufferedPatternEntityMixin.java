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
 @Unique private RefundCarrier extra$refund;
 @Override public RefundCarrier mmcrExtra$activeRefund() {
  return extra$refund != null && extra$refund.active() ? extra$refund : null;
 }
 @Override public RefundCarrier mmcrExtra$refundScope() {
  if (!extra$buffered()) return null;
  if (extra$refund == null) extra$refund = new RefundCarrier();
  return extra$refund;
 }
 public BufferedPatternQueue extraQueue(){
  if(extra$queue==null)extra$queue=new BufferedPatternQueue();
  return extra$queue;
 }
 @Unique private boolean extra$buffered() {
  return ((PatternInterfaceBlockEntity)(Object)this).kind() instanceof ExtraPatternKind kind && kind.buffered();
 }
 @Inject(method="onHostedChange",at=@At("HEAD"),require=1,allow=1)
 private void extra$hostedChanged(CallbackInfo ci){if(extra$queue!=null)extra$queue.hostedChanged();}
 @Inject(method={"onNetworkChanged","onNativeReturnInventoryDrained"},at=@At("TAIL"),require=2,allow=2)
 private void extra$wake(CallbackInfo ci){if(extra$queue!=null)extra$queue.wake();}
 @Inject(method="getUpdateTag",at=@At("RETURN"))
 private void extra$privateQueue(HolderLookup.Provider registries,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<CompoundTag> ci) {
  if (extra$queue!=null) ci.getReturnValue().remove(BufferedPatternQueue.SAVE);
 }
 // A type-II block carries unstarted materials. Do not refund them as well as copying them into
 // the item. The native ledger is marked REFUND in the carrier and settles when the block rejoins AE.
 @WrapOperation(method={"dropContents()V","tryLocalHostedRefund()V"},require=2,allow=2,at=@At(value="INVOKE",target="Lcn/howxu/mmcr/compat/appliedenergistics2/loaded/storage/HostedPatternInventory;refund(Lappeng/api/storage/MEStorage;Lappeng/api/networking/security/IActionSource;Z)V"))
 private void extra$carryHosted(HostedPatternInventory inv, MEStorage storage, IActionSource source,
                               boolean dismantling, Operation<Void> original){
  if (!extra$buffered()) {
   original.call(inv,storage,source,dismantling);
   return;
  }
  if (dismantling || inv.isEmpty()) return;
  var scope = mmcrExtra$refundScope();
  if (!scope.enter(RefundCarrier.Path.HOSTED)) return;
  try {
   original.call(inv,storage,source,false);
  } finally {
   scope.leave(RefundCarrier.Path.HOSTED, (PatternInterfaceBlockEntity)(Object)this);
  }
 }

 @Inject(method="saveAdditional",at=@At("TAIL")) private void save(CompoundTag t,HolderLookup.Provider r,CallbackInfo ci){if(extra$queue!=null)extra$queue.write(t,r);}
 @Inject(method="loadAdditional",at=@At("TAIL")) private void load(CompoundTag t,HolderLookup.Provider r,CallbackInfo ci){if(extra$buffered() && (extra$queue!=null || t.contains(BufferedPatternQueue.SAVE)))extraQueue().read(t,r);}
 @Inject(method="collectImplicitComponents",at=@At("TAIL")) private void carrier(DataComponentMap.Builder b,CallbackInfo ci){
  var h=(PatternInterfaceBlockEntity)(Object)this;if(!extra$buffered()||h.getLevel()==null||h.getLevel().isClientSide()||((extra$queue==null||extra$queue.size()==0)&&h.hostedPatterns().isEmpty()))return;
  var old=b.build().get(DataComponents.BLOCK_ENTITY_DATA);var tag=old==null?new CompoundTag():old.copyTag();
  if(extra$queue!=null)extra$queue.write(tag,h.getLevel().registryAccess());
  if(!h.hostedPatterns().isEmpty()){
   RefundCarrier.writeRemaining(h.hostedPatterns(),tag,h.getLevel().registryAccess(),h.getLevel().getGameTime());
  }
  tag.putString("id",net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(h.getType()).toString());
  b.set(DataComponents.BLOCK_ENTITY_DATA,CustomData.of(tag));
 }
}
