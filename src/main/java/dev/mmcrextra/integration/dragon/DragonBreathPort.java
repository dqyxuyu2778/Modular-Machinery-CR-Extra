package dev.mmcrextra.integration.dragon;

import cn.howxu.mmcr.api.capability.facet.AvailabilityFacet.Fact;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import com.iafenvoy.iceandfire.api.DragonBreathReceiver;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dev.mmcrextra.integration.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Direct dragonforge contact. AE storage, bottles and ordinary fire cannot energize this port. */
public final class DragonBreathPort extends CorePortEntity implements DragonBreathReceiver {
    private final BreathWindow contacts = new BreathWindow();
    private Set<String> wanted = Set.of();

    public DragonBreathPort(BlockPos pos, BlockState state, CorePortKind kind) {
        super(pos, state, kind);
    }
    @Override public boolean wantsBreath(DragonBaseEntity dragon) {
        return !isRemoved() && !linkedControllerPositions().isEmpty() && wanted.contains(dragon.dragonType.name());
    }
    @Override public void onBreathContact(DragonBaseEntity dragon) {
        if (level instanceof ServerLevel server && wantsBreath(dragon)
                && contacts.contact(dragon.dragonType.name(), server.getGameTime())) signalChanged();
    }
    public boolean receives(String dragon) {
        // Never read a world, block entity or mutable contact map on a planner thread.
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread()) return contacts.snapshot().contains(dragon);
        return level instanceof ServerLevel world && !isRemoved() && contacts.live(dragon, world.getGameTime());
    }
    @Override public String details() { return String.join(";", new TreeSet<>(contacts.snapshot())); }
    @Override public Map<ResourceLocation, Fact> availability(ResourceLocation family) {
        return Map.of(family, signalFact());
    }

    private void refreshNeeded(ServerLevel server) {
        Set<String> result = new HashSet<>();
        for (BlockPos position : linkedControllerPositions()) {
            if (!server.isLoaded(position) || !(server.getBlockEntity(position) instanceof MachineControllerBlockEntity controller)) continue;
            for (var recipe : controller.recipesForMachine())
                for (var condition : recipe.requirements())
                    if (condition instanceof DragonBreathRequirement r) result.add(r.dragon());
        }
        wanted = Set.copyOf(result);
    }

    private void callDragons(ServerLevel world) {
        if (wanted.isEmpty()) return;
        if (wanted.size() == 1) {
            DragonBreathReceiver.request(this);
            return;
        }
        // Do not let the first dragon keep all other species from starting a stream.
        var needed = new HashSet<>(wanted);
        var nearby = world.getEntitiesOfClass(DragonBaseEntity.class, new AABB(worldPosition).inflate(50));
        for (var dragon : nearby) if (worldPosition.equals(dragon.burningTarget)
                && DragonBreathReceiver.reachable(world, worldPosition, dragon)) needed.remove(dragon.dragonType.name());
        for (var dragon : nearby) {
            if (needed.isEmpty()) break;
            String name = dragon.dragonType.name();
            if (dragon.burningTarget == null && needed.contains(name)
                    && DragonBreathReceiver.reachable(world, worldPosition, dragon)) {
                dragon.burningTarget = worldPosition.immutable();
                needed.remove(name);
            }
        }
    }

    @Override public void tickCore() {
        if (!(level instanceof ServerLevel world)) return;
        long t = world.getGameTime();
        if (linkedControllerPositions().isEmpty()) wanted = Set.of();
        else if (Math.floorMod(t + worldPosition.asLong(), 20) == 0) {
            refreshNeeded(world);
            callDragons(world);
        }
        if (contacts.expire(t, wanted)) signalChanged();
    }
    @Override public void setRemoved() { contacts.clear(); wanted = Set.of(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { contacts.clear(); wanted = Set.of(); super.onChunkUnloaded(); }
}
