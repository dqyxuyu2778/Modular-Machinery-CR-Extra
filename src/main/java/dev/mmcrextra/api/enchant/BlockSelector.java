package dev.mmcrextra.api.enchant;

import java.util.Map;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Tags are expanded against this reload's registry, never against the last world's tags. */
public record BlockSelector(boolean restrictBlocks, Set<Block> blocks,
                            Set<BlockEntityType<?>> entityTypes, Map<String, String> state) {
    public static final BlockSelector ANY = new BlockSelector(false, Set.of(), Set.of(), Map.of());

    public BlockSelector {
        blocks = Set.copyOf(blocks);
        entityTypes = Set.copyOf(entityTypes);
        state = Map.copyOf(state);
        if (!restrictBlocks && !blocks.isEmpty()) throw new IllegalArgumentException("Missing block constraint");
    }

    public boolean matches(BlockState candidate, @Nullable BlockEntityType<?> type) {
        if (this == ANY) return true;
        if (restrictBlocks && !blocks.contains(candidate.getBlock())) return false;
        if (!entityTypes.isEmpty() && (type == null || !entityTypes.contains(type))) return false;
        for (var e : state.entrySet()) {
            var property = candidate.getBlock().getStateDefinition().getProperty(e.getKey());
            if (property == null || !candidate.getValue(property).equals(property.getValue(e.getValue()).orElse(null)))
                return false;
        }
        return true;
    }
}
