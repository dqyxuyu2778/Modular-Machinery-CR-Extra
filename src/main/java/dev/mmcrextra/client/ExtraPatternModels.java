package dev.mmcrextra.client;

import cn.howxu.mmcr.api.machine.MachineAppearanceSpec;
import cn.howxu.mmcr.client.model.*;
import com.google.common.collect.ImmutableList;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.pattern.ExtraPatternBlock;
import dev.mmcrextra.pattern.ExtraPatternKind;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.EnumSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;

public final class ExtraPatternModels {
    private static final Map<Block, RuntimeBlockModelDefinition> CACHE = new ConcurrentHashMap<>();

    static RuntimeBlockModelDefinition match(Block block) {
        return block instanceof ExtraPatternBlock pattern ? definition(pattern) : null;
    }

    public static RuntimeBlockModelDefinition definition(ExtraPatternBlock block) {
        return CACHE.computeIfAbsent(block, b -> {
            var kind = (ExtraPatternKind) block.kind();
            var id = MMCRExtra.extraId(kind.id());
            // Only Extra blocks use these marks. The native pattern frames remain unchanged.
            var nativeFrame = ResourceLocation.parse(kind.slots() > 9
                    ? "mmcr:block/extendedae/eae_me_extended_pattern_interface"
                    : "mmcr:block/appliedenergistics2/ae2_pattern_interface");
            var description = new DynamicOverlayItemModel.Description(
                    DynamicOverlayBakedModel.Kind.PORT, null, kind,
                    ResourceLocation.parse("mmcr:block/dynamic_io_port"),
                    MachineAppearanceSpec.defaults().formedPortTextureSource(),
                    ImmutableList.of(nativeFrame, MMCRExtra.extraId("block/overlay/port/" + kind.id())),
                    null, EnumSet.allOf(Direction.class));
            return new RuntimeBlockModelDefinition(block, kind.id(), DynamicOverlayBakedModel.Kind.PORT,
                    new RuntimeMachineModelRegistry.RuntimeBlockStateDefinition(id,
                            List.of(new RuntimeMachineModelRegistry.RuntimeVariant(
                                    "", DynamicOverlayModelLoader.PORT_ID))), description);
        });
    }
}
