package dev.mmcrextra.api.enchant;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Ephemeral, one traversal. Retain only finish()'s immutable result, never this object. */
public final class EnchantScan implements StatProvider.Sink {
    private final EnchantData data;
    private final ReceiverPolicy policy;
    @Nullable private final ServerLevel world;
    private Map<ResourceLocation, BigDecimal> sums;
    private BlockState source;
    private BlockEntityType<?> sourceType;
    private boolean allowedSource, invalid;
    private final boolean nativeFiltered, collectCustom;

    static EnchantScan invalid(EnchantData data) { return new EnchantScan(data, null, ReceiverPolicy.NONE); }

    EnchantScan(EnchantData data, @Nullable ServerLevel world, ReceiverPolicy policy) {
        this.data = data;
        this.policy = policy;
        this.world = world;
        this.invalid = world == null;
        this.nativeFiltered = filtersNative(policy);
        this.collectCustom = !data.custom().isEmpty() && policy.permitsCustom();
    }

    private static boolean filtersNative(ReceiverPolicy policy) {
        if (policy == ReceiverPolicy.ALL) return false;
        if (!policy.sources().equals(BlockSelector.ANY)) return true;
        for (var id : IndustrialEnchanting.NATIVE.keySet())
            if (!policy.allows(id) || !policy.rule(id).equals(ReceiverPolicy.Rule.DEFAULT)) return true;
        return false;
    }

    public boolean valid() { return !invalid; }
    public ReceiverPolicy policy() { return policy; }
    public long version() { return data.version(); }
    public boolean nativeFiltered() { return nativeFiltered; }

    public boolean supports(ResourceLocation id) {
        return valid() && data.definition(id) != null && policy.allows(id);
    }

    /** Pass the exact already-selected position and state from the industrial machine. */
    public void add(BlockPos pos, BlockState state) {
        if (invalid || world == null) return;
        BlockEntity entity = null;
        if (state.hasBlockEntity()) {
            var chunk = world.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) { invalid = true; return; }
            entity = chunk.getBlockEntities().get(pos);
            if (entity != null && entity.isRemoved()) { invalid = true; return; }
        }
        source = state;
        sourceType = entity == null ? null : entity.getType();
        allowedSource = policy.sources().matches(state, sourceType);
        if (!allowedSource || !collectCustom) return;
        var providers = data.providers(state.getBlock());
        for (int i = 0; i < providers.size(); i++) {
            var p = providers.get(i);
            if (p.selector().matches(state, sourceType))
                for (var e : p.stats().entrySet()) contribute(e.getKey(), e.getValue(), false);
        }
        StatProvider block = IndustrialEnchanting.provider(state.getBlock());
        StatProvider be = entity == null ? null : IndustrialEnchanting.provider(entity);
        if (block != null || be != null) {
            boolean any = false;
            for (var id : data.custom()) if (accepts(id)) { any = true; break; }
            if (any) {
                if (block != null) block.contribute(world, pos, state, entity, this);
                if (be != null && be != block) be.contribute(world, pos, state, entity, this);
            }
        }
    }

    private boolean sourceAccepted(ResourceLocation id, boolean dynamic) {
        if (!allowedSource || !supports(id)) return false;
        var rule = policy.rule(id);
        return (!dynamic || rule.allowDynamic()) && rule.sources().matches(source, sourceType);
    }

    public boolean acceptsNative(ResourceLocation id) {
        return IndustrialEnchanting.isNative(id) && sourceAccepted(id, source != null && source.hasBlockEntity());
    }

    /** Apply to one native value before handing it to the original builder, without changing its cap. */
    public float nativeContribution(ResourceLocation id, float value) {
        if (!acceptsNative(id)) return 0;
        var rule = policy.rule(id);
        if (!rule.allowNegative() && value < 0) return 0;
        float adjusted = (float)(value * rule.multiplier());
        if (!Float.isFinite(adjusted)) { invalid = true; return 0; }
        return adjusted;
    }

    @Override public boolean accepts(ResourceLocation id) {
        return !IndustrialEnchanting.isNative(id) && sourceAccepted(id, true);
    }

    @Override public void add(ResourceLocation id, double contribution) {
        if (!Double.isFinite(contribution)) throw new IllegalArgumentException("Non-finite contribution for " + id);
        if (IndustrialEnchanting.isNative(id))
            throw new IllegalArgumentException("Use Apothic Enchanting's native provider for " + id);
        contribute(id, contribution, true);
    }

    private void contribute(ResourceLocation id, double value, boolean dynamic) {
        if (!sourceAccepted(id, dynamic) || value < 0 && !policy.rule(id).allowNegative()) return;
        if (sums == null) sums = new HashMap<>();
        // Explicit zero is different from a missing provider (which uses the default).
        sums.merge(id, BigDecimal.valueOf(value), BigDecimal::add);
    }

    public StatSnapshot finish(double eterna, double quanta, double arcana) {
        if (invalid) return StatSnapshot.EMPTY;
        var values = new HashMap<ResourceLocation, Double>();
        nativeValue(values, IndustrialEnchanting.ETERNA, eterna);
        nativeValue(values, IndustrialEnchanting.QUANTA, quanta);
        nativeValue(values, IndustrialEnchanting.ARCANA, arcana);
        if (!collectCustom) return invalid ? StatSnapshot.EMPTY : new StatSnapshot(true, values);
        for (var id : data.custom()) {
            if (!policy.allows(id)) continue;
            var definition = data.definition(id);
            var rule = policy.rule(id);
            var sum = sums == null ? null : sums.get(id);
            double value = sum == null ? definition.defaultValue()
                    : sum.multiply(BigDecimal.valueOf(rule.multiplier())).doubleValue();
            values.put(id, rule.clamp(definition, value));
        }
        return invalid ? StatSnapshot.EMPTY : new StatSnapshot(true, values);
    }

    private void nativeValue(Map<ResourceLocation, Double> values, ResourceLocation id, double value) {
        if (!policy.allows(id)) return;
        if (!Double.isFinite(value)) { invalid = true; return; }
        values.put(id, policy.rule(id).clamp(data.definition(id), value));
    }
}
