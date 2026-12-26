package dev.mmcrextra.botania;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.common.block.block_entity.mana.ManaPoolBlockEntity;
import velrondevs.botania.registry.BotaniaBlocks;

/** Compatibility for Revived's concrete ManaPoolBlock and ManaPoolBlockEntity checks. */
public final class PortalPools {
    private PortalPools() {}
    public static boolean servedByPort(Level level, BlockPos crystal) {
        return level != null && level.hasChunkAt(crystal) && level.getBlockState(crystal).is(BotaniaBlocks.naturaPylon)
                && level.getBlockEntity(crystal.below()) instanceof RevivedPool port && port.isOutputtingPower();
    }
    public static boolean mixed(Level level, List<BlockPos> crystals) {
        for (var pos : crystals) if (servedByPort(level, pos)) return true;
        return false;
    }
    public static boolean debit(Level level, List<BlockPos> crystals, int cost) {
        if (level == null || level.isClientSide || crystals.size() < 2 || cost < 0) return false;
        var pools = new ArrayList<ManaPool>(crystals.size());
        var seen = new HashSet<BlockPos>();
        for (var crystal : crystals) {
            if (!seen.add(crystal) || !level.hasChunkAt(crystal) || !level.getBlockState(crystal).is(BotaniaBlocks.naturaPylon)) return false;
            var entity = level.getBlockEntity(crystal.below());
            if (entity instanceof RevivedPool port && port.isOutputtingPower()) pools.add(port);
            else if (entity instanceof ManaPoolBlockEntity vanilla) pools.add(vanilla);
            else return false;
        }
        int each = cost / pools.size(), remainder = cost % pools.size();
        for (int i = 0; i < pools.size(); ++i) {
            if (pools.get(i).getCurrentMana() < each + (i < remainder ? 1 : 0)) return false;
        }
        for (int i = 0; i < pools.size(); ++i) {
            ManaPool pool = pools.get(i);
            pool.receiveMana(-each - (i < remainder ? 1 : 0));
            if (pool instanceof ManaPoolBlockEntity vanilla) vanilla.craftingEffect(false);
        }
        return true;
    }
}
