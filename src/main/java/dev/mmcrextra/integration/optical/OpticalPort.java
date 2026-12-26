package dev.mmcrextra.integration.optical;

import cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact;
import dev.mmcrextra.integration.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

public final class OpticalPort extends CorePortEntity {
    private final BeamContacts contacts = new BeamContacts();
    public OpticalPort(BlockPos pos, BlockState state, CorePortKind kind) { super(pos, state, kind); }

    void contact(Direction face, String band, float intensity, String polar, int color, List<String> tags, long now) {
        if (!isRemoved() && contacts.touch(face.ordinal(),
                new BeamReading(band, intensity, polar, color, face.getSerializedName(), tags), now))
            signalChanged();
    }
    void lost(Direction face, long now) {
        if (contacts.lost(face.ordinal(), now)) signalChanged();
    }
    boolean accepts(OpticalRequirement condition) {
        return !isRemoved() && level != null && contacts.any(level.getGameTime(), condition::matches);
    }
    @Override public String details() { return level == null ? "" : contacts.encode(level.getGameTime()); }
    @Override public Map<ResourceLocation, Fact> availability(ResourceLocation family) {
        return Map.of(family, signalFact());
    }
    @Override public void tickCore() {
        if (level != null && !level.isClientSide && contacts.expire(level.getGameTime())) signalChanged();
    }
    @Override public void setRemoved() { contacts.clear(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { contacts.clear(); super.onChunkUnloaded(); }
}
