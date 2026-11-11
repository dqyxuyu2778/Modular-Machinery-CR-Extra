package dev.mmcrextra.compat;
import dev.mmcrextra.integration.CorePortEntity;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.ui.IBoxElement;
/** Remove only MMCR's duplicate line after collection; the AE provider stays authoritative. */
public final class NativeJadeDedup implements snownee.jade.api.callback.JadeTooltipCollectedCallback {
 @Override public void onTooltipCollected(IBoxElement box,Accessor<?> accessor){if(accessor.getTarget() instanceof CorePortEntity)box.getTooltip().remove(ResourceLocation.fromNamespaceAndPath("mmcr","ae2_input_interface_grid"));}
}
