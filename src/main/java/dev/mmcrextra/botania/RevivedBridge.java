package dev.mmcrextra.botania;

import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.type.CapabilityCreationContext;
import cn.howxu.mmcr.compat.botania.*;
import cn.howxu.mmcr.internal.port.IOPortKind;
import cn.howxu.mmcr.internal.tile.IOPortBlockEntity;
import cn.howxu.mmcr.registry.ModBlockEntities;
import cn.howxu.mmcr.util.IOType;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import velrondevs.botania.api.BotaniaCapabilities;

/** One native MMCR port family, with the Revived transport API on the outside. */
public final class RevivedBridge implements BotaniaBridge {
    private final List<IOPortKind> ports = List.of(new ManaPortKind(BotaniaManaIds.INPUT, IOType.INPUT),
            new ManaPortKind(BotaniaManaIds.OUTPUT, IOType.OUTPUT));

    @Override public boolean available() { return true; }
    @Override public List<IOPortKind> portKinds() { return ports; }

    @Override public Block createBlock(IOPortKind kind, BlockBehaviour.Properties properties, Supplier<? extends BlockEntityType<?>> type) {
        return new RevivedPoolBlock(kind, properties, type);
    }
    @Override public IOPortBlockEntity createPort(BlockPos pos, BlockState state, IOPortKind kind) {
        return new RevivedPool(pos, state, kind);
    }
    @Override public MachineCapability createCapability(CapabilityCreationContext ctx) {
        if (!(ctx.host() instanceof RevivedPool port)) throw new IllegalArgumentException("Expected a Revived mana pool port");
        return new ManaPortCapability(port, port.tank(), port.ioType());
    }
    @Override public void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (var kind : ports) {
            var type = ModBlockEntities.BES.get(kind.id()).get();
            event.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER, type, (be, side) -> (RevivedPool) be);
            event.registerBlockEntity(BotaniaCapabilities.SPARK_ATTACHABLE, type, (be, side) -> (RevivedPool) be);
            event.registerBlockEntity(BotaniaCapabilities.WANDABLE, type, (be, side) -> (RevivedPool) be);
        }
    }
    @Override public void tick(IOPortBlockEntity port) {
        if (port instanceof RevivedPool pool) pool.exchange();
    }
}
