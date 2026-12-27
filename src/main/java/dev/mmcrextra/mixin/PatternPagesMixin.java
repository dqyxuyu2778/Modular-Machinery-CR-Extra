package dev.mmcrextra.mixin;

import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.implementations.PatternProviderMenu;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.PatternInterfaceMenu;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.mmcrextra.pattern.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=PatternInterfaceMenu.class,remap=false)
public abstract class PatternPagesMixin extends PatternProviderMenu implements ExtraPatternMenu.Access {
    @Unique private ExtraPatternMenu extra$pages;
    protected PatternPagesMixin(MenuType<? extends PatternProviderMenu> type,int id, Inventory inv,PatternProviderLogicHost host) {
        super(type,id,inv,host);
    }
    @Override public ExtraPatternMenu extra$pages(){return extra$pages;}

    @Inject(method="<init>",at=@At("TAIL"))
    private void extra$attach(MenuType<?> type,int id,Inventory inventory,PatternProviderLogicHost host,CallbackInfo ci) {
        if (host instanceof PatternInterfaceBlockEntity port && port.kind() instanceof ExtraPatternKind kind)
            extra$pages = new ExtraPatternMenu((PatternInterfaceMenu)(Object)this,port,kind,
                    // A protected method reference leaves the mixin type in javac's static bridge.
                    slot -> addDataSlot(slot));
    }
    @Inject(method="clickMenuButton",at=@At("HEAD"),cancellable=true)
    private void extra$page(Player player,int id,CallbackInfoReturnable<Boolean> ci) {
        if (extra$pages==null || id<ExtraPatternMenu.PAGE || id>=ExtraPatternMenu.PAGE+extra$pages.pages()) return;
        boolean ok=player.containerMenu==this && !player.isSpectator() && stillValid(player)
                && extra$pages.setPage(id-ExtraPatternMenu.PAGE);
        if (ok) broadcastChanges();
        ci.setReturnValue(ok);
    }
    @Inject(method="hasHostedMaterials",at=@At("HEAD"),cancellable=true)
    private void extra$balance(CallbackInfoReturnable<Boolean> ci) {
        if (extra$pages!=null && extra$pages.buffered()) ci.setReturnValue(extra$pages.hasLocalBalance());
    }
    @WrapOperation(method="clickMenuButton(Lnet/minecraft/world/entity/player/Player;I)Z",require=1,allow=1,at=@At(value="INVOKE",
        target="Lcn/howxu/mmcr/compat/appliedenergistics2/loaded/tile/PatternInterfaceBlockEntity;requestGroupHostedRefund()V"))
    private void extra$refundLocal(PatternInterfaceBlockEntity owner,Operation<Void> original) {
        // This call site is after all native server-side validity and permission checks.
        if (extra$pages!=null && extra$pages.buffered())
            ((BufferedHost)(Object)owner).extraQueue().requestRefund(owner);
        else original.call(owner);
    }
}
