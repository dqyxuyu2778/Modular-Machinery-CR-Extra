package dev.mmcrextra.integration.spiritus;

import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.spiritus.WorldSpiritusHandler;
import dev.mmcrextra.integration.CorePortEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.chunk.LevelChunk;
import java.util.*;

/** Native chunk attachment owns all storage. Tokens survive native copy-on-write attachment updates. */
public final class SpiritusAccess {
    private static final Map<LevelChunk, Object[]> IDENTITIES = Collections.synchronizedMap(new WeakHashMap<>());
    private SpiritusAccess() {}
    public static Object identity(CorePortEntity port, SpiritusType type) {
        var chunk = port.getLevel().getChunkAt(port.getBlockPos());
        return IDENTITIES.computeIfAbsent(chunk, ignored -> Arrays.stream(SpiritusType.values()).map(t -> new Object()).toArray())[type.ordinal()];
    }
    public static double amount(CorePortEntity port, SpiritusType type) {
        return WorldSpiritusHandler.getCurrentSpiritus(port.getLevel(), port.getBlockPos(), type);
    }
    public static double drain(CorePortEntity port, SpiritusType type, double amount) {
        return WorldSpiritusHandler.drainSpiritusFromChunk(port.getLevel(), port.getBlockPos(), type, amount);
    }
    public static String format(double amount) { return java.math.BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString(); }
    public static Component name(SpiritusType type) { return Component.translatable("spiritus.neovitae." + type.getSerializedName()); }
    public static String readings(CorePortEntity port) {
        return Arrays.stream(SpiritusType.values()).map(t -> format(amount(port,t))).collect(java.util.stream.Collectors.joining(";"));
    }
}
