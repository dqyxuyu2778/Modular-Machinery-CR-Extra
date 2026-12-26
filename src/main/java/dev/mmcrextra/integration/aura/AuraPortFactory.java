package dev.mmcrextra.integration.aura;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.aura.IAuraChunk;
import dev.mmcrextra.integration.CorePortEntity;
import dev.mmcrextra.integration.CorePortKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import static dev.mmcrextra.integration.aura.AuraRequirement.Pool;

/** Isolate the optional Thaumaturge linkage. No tank, local inventory, relay or neighbor scan. */
public final class AuraPortFactory {
    private AuraPortFactory() {}

    public static CorePortEntity create(BlockPos pos, BlockState state, CorePortKind kind) {
        return new Port(pos, state, kind);
    }

    private static final class Port extends CorePortEntity implements AuraTap {
        private final Pool pool;
        private int reported = -1;
        private boolean unloading;

        Port(BlockPos position, BlockState state, CorePortKind kind) {
            super(position, state, kind);
            pool = switch (kind) {
                case VIS_INPUT -> Pool.VIS;
                case FLUX_INPUT -> Pool.FLUX;
                default -> throw new IllegalArgumentException("Not an aura input hatch");
            };
        }

        @Override public Pool pool() { return pool; }

        @Override public IAuraChunk chunk() {
            if (unloading || isRemoved() || !(level instanceof ServerLevel world)
                    || !world.getServer().isSameThread() || !world.hasChunkAt(worldPosition)) return null;
            // For a loaded chunk this is its actual attachment, shared by every hatch in that chunk.
            return AuraHelper.of(world, worldPosition);
        }

        @Override public float available() {
            var data = chunk();
            if (data == null) return 0;
            return pool == Pool.VIS ? data.getVis() : data.getFlux();
        }

        @Override public boolean take(int amount) {
            if (amount <= 0 || points() < amount) return false;
            float taken = pool == Pool.VIS ? AuraHelper.drainVis(level, worldPosition, amount, false)
                                         : AuraHelper.drainFlux(level, worldPosition, amount, false);
            if (taken != amount) {
                if (taken > 0 && Float.isFinite(taken)) restore(taken);
                return false;
            }
            refreshSensors();
            return true;
        }

        private void restore(float amount) {
            if (pool == Pool.VIS) AuraHelper.addVis(level, worldPosition, amount);
            else AuraHelper.addFlux(level, worldPosition, amount);
        }

        @Override public void refund(int amount) {
            restore(amount);
            refreshSensors();
        }
        @Override public long storedAmount() { return points(); }
        @Override public String details() {
            // Show actual fractions without rounding a near-integer up to the next spendable point.
            float value = available();
            return value >= 0 && Float.isFinite(value)
                    ? new java.math.BigDecimal(Float.toString(value)).setScale(2, java.math.RoundingMode.DOWN)
                            .stripTrailingZeros().toPlainString() : "0";
        }

        @Override public void refreshSensors() {
            if (!(level instanceof ServerLevel) || unloading || isRemoved()) return;
            int current = points();
            if (current != reported) {
                reported = current;
                signalChanged();
            }
        }

        @Override public void tickCore() {
            if (level instanceof ServerLevel && (level.getGameTime() + worldPosition.asLong()) % 10 == 0)
                refreshSensors();
        }
        @Override public void onLoad() { unloading = false; reported = -1; super.onLoad(); }
        @Override public void onChunkUnloaded() { unloading = true; super.onChunkUnloaded(); }
        @Override public void setRemoved() { unloading = true; super.setRemoved(); }
    }
}
