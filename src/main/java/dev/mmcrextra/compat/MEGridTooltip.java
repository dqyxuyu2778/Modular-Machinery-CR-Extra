package dev.mmcrextra.compat;
import appeng.api.integrations.igtooltip.*;
import appeng.integration.modules.igtooltip.blocks.GridNodeStateDataProvider;
import dev.mmcrextra.integration.*;
public final class MEGridTooltip implements TooltipProvider {
 public void registerCommon(CommonRegistration r){r.addBlockEntityData(dev.mmcrextra.MMCRExtra.id("mmcr_grid_node"),CorePortEntity.class,new GridNodeStateDataProvider());}
 public void registerClient(ClientRegistration r){r.addBlockEntityBody(CorePortEntity.class,CorePortBlock.class,dev.mmcrextra.MMCRExtra.id("mmcr_grid_node"),new GridNodeStateDataProvider());}
}


