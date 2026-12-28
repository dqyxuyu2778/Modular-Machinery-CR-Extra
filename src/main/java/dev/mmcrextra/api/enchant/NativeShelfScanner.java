package dev.mmcrextra.api.enchant;

import dev.shadowsoffire.apothic_enchanting.api.EnchantmentStatBlock;
import dev.shadowsoffire.apothic_enchanting.table.EnchantingStatRegistry;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import static dev.mmcrextra.api.enchant.IndustrialEnchanting.*;

/** Optional Apothic Enchanting adapter, called only by industrial receivers, never the table. */
public final class NativeShelfScanner {
    private NativeShelfScanner() {}

    public record Result(EnchantmentTableStats nativeStats, StatSnapshot snapshot, boolean nativeFiltered) {}
    private static final Result INVALID = new Result(EnchantmentTableStats.INVALID, StatSnapshot.EMPTY, false);

    public static Result scan(Level level, BlockPos receiver, BlockPos center) {
        var scan = IndustrialEnchanting.begin(level, receiver);
        if (!scan.valid() || !(level instanceof ServerLevel world)) return INVALID;
        // Check the footprint, including all transmission cells, without loading a neighbour.
        var chunks = world.getChunkSource();
        for (int x = (center.getX() - 2) >> 4; x <= (center.getX() + 2) >> 4; ++x)
            for (int z = (center.getZ() - 2) >> 4; z <= (center.getZ() + 2) >> 4; ++z)
                if (chunks.getChunkNow(x, z) == null) return INVALID;

        var builder = new EnchantmentTableStats.Builder();
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (!EnchantmentTableStats.canReadStatsFrom(level, center, offset)) continue;
            var source = center.offset(offset);
            var state = world.getBlockState(source);
            if (state.isAir()) continue;
            scan.add(source, state);
            if (!scan.nativeFiltered()) EnchantmentTableStats.gatherStats(builder, world, source);
            else filtered(builder, scan, state, world, source);
        }
        var stats = builder.build();
        var reading = scan.finish(stats.tableEterna(), stats.quanta(), stats.arcana());
        if (!reading.valid()) return INVALID;
        if (scan.nativeFiltered()) {
            var values = reading.values();
            stats = new EnchantmentTableStats(values.getOrDefault(ETERNA, 0d).floatValue(),
                    values.getOrDefault(QUANTA, 0d).floatValue(), values.getOrDefault(ARCANA, 0d).floatValue(),
                    stats.clues(), stats.blacklist(), stats.treasure(), stats.stable());
        }
        return new Result(stats, reading, scan.nativeFiltered());
    }

    /** Filter BEFORE the original builder groups shelves by their maxEterna. Keep the builder's base quanta. */
    private static void filtered(EnchantmentTableStats.Builder into, EnchantScan scan, BlockState state,
                                 ServerLevel level, BlockPos pos) {
        if (scan.acceptsNative(ETERNA))
            into.addEterna(scan.nativeContribution(ETERNA, EnchantingStatRegistry.getEterna(state, level, pos)),
                    EnchantingStatRegistry.getMaxEterna(state, level, pos));
        if (scan.acceptsNative(QUANTA))
            into.addQuanta(scan.nativeContribution(QUANTA, EnchantingStatRegistry.getQuanta(state, level, pos)));
        if (scan.acceptsNative(ARCANA))
            into.addArcana(scan.nativeContribution(ARCANA, EnchantingStatRegistry.getArcana(state, level, pos)));
        // Keep non-stat details identical. No registered enchantment, enchantability or table changes.
        into.addClues(EnchantingStatRegistry.getBonusClues(state, level, pos));
        var block = (EnchantmentStatBlock) state.getBlock();
        block.getBlacklistedEnchantments(state, level, pos).forEach(into::blacklistEnchant);
        if (block.allowsTreasure(state, level, pos)) into.setAllowsTreasure(true);
        if (block.providesStability(state, level, pos)) into.setStable(true);
    }
}
