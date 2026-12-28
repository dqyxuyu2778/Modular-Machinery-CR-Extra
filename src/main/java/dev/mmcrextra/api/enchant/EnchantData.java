package dev.mmcrextra.api.enchant;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Read-only generation. The indexes hold registered block types, never active instances. */
public final class EnchantData {
    record Provider(BlockSelector selector, Map<ResourceLocation, Double> stats) {}
    record Receiver(BlockSelector selector, ReceiverPolicy policy, int priority, ResourceLocation id) {}
    private final long version;
    private final Map<ResourceLocation, StatDefinition> definitions;
    private final List<ResourceLocation> custom;
    private final Map<Block, List<Provider>> providers;
    private final Map<Block, List<Receiver>> receivers;
    private final Map<ResourceLocation, StatRequirements> infusions;

    EnchantData(long version, Map<ResourceLocation, StatDefinition> definitions, List<Provider> sources,
                List<Receiver> targets, Map<ResourceLocation, StatRequirements> infusions) {
        this.version = version;
        this.definitions = Map.copyOf(definitions);
        this.custom = definitions.keySet().stream().filter(id -> !IndustrialEnchanting.isNative(id))
                .sorted(Comparator.<ResourceLocation>comparingInt(key -> definitions.get(key).order())
                        .thenComparing(Comparator.naturalOrder())).toList();
        this.infusions = Map.copyOf(infusions);
        var sourceIndex = new LinkedHashMap<Block, List<Provider>>();
        for (var source : sources)
            for (var block : source.selector.blocks())
                sourceIndex.computeIfAbsent(block, ignore -> new ArrayList<>()).add(source);
        sourceIndex.replaceAll((k,v) -> List.copyOf(v));
        this.providers = Map.copyOf(sourceIndex);
        var targetIndex = new LinkedHashMap<Block, List<Receiver>>();
        // Highest priority first. Equal priorities are resolved by stable resource ID.
        targets.stream().sorted(Comparator.comparingInt(Receiver::priority).reversed().thenComparing(Receiver::id))
                .forEach(target -> {
                    for (var block : target.selector.blocks())
                        targetIndex.computeIfAbsent(block, ignore -> new ArrayList<>()).add(target);
                });
        targetIndex.replaceAll((k,v) -> List.copyOf(v));
        this.receivers = Map.copyOf(targetIndex);
    }

    public long version() { return version; }
    public boolean active() { return !custom.isEmpty() || !receivers.isEmpty() || hasInfusions() || IndustrialEnchanting.dynamic(); }
    public Map<ResourceLocation, StatDefinition> definitions() { return definitions; }
    @Nullable public StatDefinition definition(ResourceLocation id) { return definitions.get(id); }
    public List<ResourceLocation> custom() { return custom; }
    public Map<ResourceLocation, StatRequirements> infusions() { return infusions; }
    public boolean hasInfusions() { return !infusions.isEmpty(); }
    public StatRequirements infusion(ResourceLocation recipe) { return infusions.getOrDefault(recipe, StatRequirements.EMPTY); }

    /** Constant-time gate only. A positive result always requires normal state/instance checks. */
    public boolean mayHaveReceiver(BlockState state, @Nullable BlockEntity entity) {
        return receivers.containsKey(state.getBlock()) || IndustrialEnchanting.hasReceiver(state.getBlock(), entity);
    }

    public boolean hasDynamicProvider(BlockState state, @Nullable BlockEntity entity) {
        return IndustrialEnchanting.provider(state.getBlock()) != null
                || entity != null && IndustrialEnchanting.provider(entity) != null;
    }

    public boolean mayProvide(BlockState state) {
        return providers.containsKey(state.getBlock()) || state.hasBlockEntity()
                || IndustrialEnchanting.provider(state.getBlock()) != null;
    }

    boolean dynamicBlock(Block block) {
        return IndustrialEnchanting.provider(block) != null || IndustrialEnchanting.dynamicType(block);
    }

    List<Provider> providers(Block block) { return providers.getOrDefault(block, List.of()); }

    ReceiverPolicy policy(BlockState state, @Nullable BlockEntityType<?> type, boolean defaultNone) {
        var candidates = receivers.get(state.getBlock());
        if (candidates != null)
            for (var receiver : candidates)
                if (receiver.selector.matches(state, type)) return receiver.policy;
        return defaultNone ? ReceiverPolicy.NONE : ReceiverPolicy.ALL;
    }
}
