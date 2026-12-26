package dev.mmcrextra.integration.optical;

import dev.mmcrextra.integration.CorePortBlock;
import dev.mmcrextra.integration.CorePortKind;
import java.util.List;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Terminal, not an optical repeater. A beam must hit the actual hatch. */
public final class OpticalPortBlock extends CorePortBlock implements GenericOpticalSourceBlockEntity.IBeamActivator {
    public OpticalPortBlock(CorePortKind kind) { super(kind); }

    @Override public boolean canReceive(Level level, BlockState state, BlockPos pos, BeamProperties beam) {
        return beam != null && Float.isFinite(beam.intensity()) && beam.intensity() > 0;
    }

    // Called for every complete ray every tick, including when a constant beam has no update event.
    @Override public BeamProperties transformProperties(Level level, BlockState state, BlockPos pos,
            BeamProperties beam, GenericOpticalSourceBlockEntity source, int remaining) {
        if (!level.isClientSide && canReceive(level, state, pos, beam)
                && level.getBlockEntity(pos) instanceof OpticalPort port) {
            var rgb = beam.color();
            port.contact(beam.direction().getOpposite(), beam.beamType().name(), beam.intensity(),
                    beam.polarization().name(), (rgb.getX() & 255) << 16 | (rgb.getY() & 255) << 8 | (rgb.getZ() & 255),
                    attributes(beam), level.getGameTime());
        }
        return null;
    }

    // No dependency on a particular optical extension. Unsupported attributes fail closed.
    public static List<String> attributes(BeamProperties beam) { return List.of(); }
    @Override public void onReceiveBeam(Level level, BlockState state, BlockPos pos, BeamProperties beam) {}
    @Override public void onUpdateBeam(Level level, BlockState state, BlockPos pos, BeamProperties beam) {}
    @Override public void onRemoveBeam(Level level, BlockState state, BlockPos pos, BeamProperties beam) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof OpticalPort port)
            port.lost(beam.direction().getOpposite(), level.getGameTime());
    }
    @Override public AABB getNonVisibleAABB(Level level, BlockState state, BlockPos pos) {
        return CENTERED_OFFSET;
    }
}
