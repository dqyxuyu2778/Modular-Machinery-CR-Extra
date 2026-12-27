package dev.mmcrextra.client;

import cn.howxu.mmcr.api.machine.MachineAppearanceSpec;
import cn.howxu.mmcr.internal.block.IOPortBlock;
import dev.mmcrextra.Integrations;
import cn.howxu.mmcr.client.model.*;
import com.google.common.collect.ImmutableList;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.CorePortBlock;
import dev.mmcrextra.integration.CorePortKind;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.EnumSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;

public final class CorePortModels {
    private static final Map<Block, RuntimeBlockModelDefinition> CACHE = new ConcurrentHashMap<>();

    // Do not resolve the AE2 port class until the optional dependency is present.
    private static final boolean PATTERNS = Integrations.has("ae2");

    public static RuntimeBlockModelDefinition missing(IOPortBlock port) {
        if (port instanceof CorePortBlock extra) return definition(extra);
        return PATTERNS ? ExtraPatternModels.match(port) : null;
    }

    public static RuntimeBlockModelDefinition definition(CorePortBlock block) {
        return CACHE.computeIfAbsent(block, b -> {
            var kind = (CorePortKind) block.kind();
            var insert = MMCRExtra.extraId("block/overlay/port/" + kind.id());
            // The original ME frame/direction animation remains a separate native layer.
            // Never bake the casing into the insert: MMCR resolves the machine's CTM base.
            var overlays = kind.me
                    ? ImmutableList.of(ResourceLocation.parse("mmcr:block/appliedenergistics2/"
                            + (kind.output ? "ae2_output" : "ae2_input")), insert)
                    // An 8x8 direction ring would obscure the Dragonforge jaws. Retain the
                    // native casing and resolve the input pulse from a separate tip mask.
                    : kind == CorePortKind.DRAGON_BREATH_INPUT
                    ? ImmutableList.of(insert, MMCRExtra.extraId("block/overlay/port/" + kind.id() + "_light"))
                    : ImmutableList.of(insert, ResourceLocation.parse("mmcr:block/overlay/direction/"
                            + (kind.output ? "output" : "input")));
            var description = new DynamicOverlayItemModel.Description(
                    DynamicOverlayBakedModel.Kind.PORT, null, kind,
                    ResourceLocation.parse("mmcr:block/dynamic_io_port"),
                    MachineAppearanceSpec.defaults().formedPortTextureSource(),
                    overlays, null, EnumSet.allOf(Direction.class));
            return new RuntimeBlockModelDefinition(b, kind.id(), DynamicOverlayBakedModel.Kind.PORT,
                    new RuntimeMachineModelRegistry.RuntimeBlockStateDefinition(kind.resourceId(),
                            List.of(new RuntimeMachineModelRegistry.RuntimeVariant(
                                    "", DynamicOverlayModelLoader.PORT_ID))), description);
        });
    }
}
