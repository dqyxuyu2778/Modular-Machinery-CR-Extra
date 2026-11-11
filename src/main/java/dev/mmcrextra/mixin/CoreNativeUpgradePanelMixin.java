package dev.mmcrextra.mixin;
import appeng.client.gui.ICompositeWidget;
import appeng.client.gui.WidgetContainer;
import appeng.client.gui.widgets.UpgradesPanel;
import java.util.Map;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thaumicenergistics_ce.client.gui.EssentiaUpgradeTooltip;
/** Thaumic Energistics and Applied Flux both add the native panel to pattern screens. */
@Mixin(value=WidgetContainer.class,remap=false)
public abstract class CoreNativeUpgradePanelMixin {
 @Shadow @Final private Map<String,ICompositeWidget> compositeWidgets;
 @Inject(method="add(Ljava/lang/String;Lappeng/client/gui/ICompositeWidget;)V",at=@At("HEAD"),cancellable=true)
 private void eotp$reuseNativePanel(String id,ICompositeWidget incoming,CallbackInfo ci){
  // Preserve the original panel, its complete native upgrade-slot list and essentia filter.
  // Do not suppress unrelated widget ID errors.
  if("upgrades".equals(id) && incoming instanceof UpgradesPanel
      && compositeWidgets.get(id) instanceof UpgradesPanel
      && compositeWidgets.get(id) instanceof EssentiaUpgradeTooltip) ci.cancel();
 }
}
