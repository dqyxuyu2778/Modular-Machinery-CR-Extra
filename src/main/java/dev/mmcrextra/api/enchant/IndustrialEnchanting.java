package dev.mmcrextra.api.enchant;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

/** Entry point. Global state contains only immutable configuration and registrations by block/type. */
public final class IndustrialEnchanting {
    public static final ResourceLocation ETERNA = ResourceLocation.parse("apothic_enchanting:eterna");
    public static final ResourceLocation QUANTA = ResourceLocation.parse("apothic_enchanting:quanta");
    public static final ResourceLocation ARCANA = ResourceLocation.parse("apothic_enchanting:arcana");
    static final Map<ResourceLocation, StatDefinition> NATIVE = Map.of(
            ETERNA, nativeStat(0x56AF57, "eterna", "", -3),
            QUANTA, nativeStat(0xE66A59, "quanta", "%", -2),
            ARCANA, nativeStat(0xC189EC, "arcana", "%", -1));
    static final EnchantData EMPTY = new EnchantData(0, NATIVE, List.of(), List.of(), Map.of());
    private static final Map<Object, StatProvider> PROVIDERS = new ConcurrentHashMap<>();
    private static final Map<Object, StatReceiver> RECEIVERS = new ConcurrentHashMap<>();
    private static final Set<BlockEntityType<?>> NATIVE_ONLY = ConcurrentHashMap.newKeySet();
    static volatile EnchantData server = EMPTY, client = EMPTY;

    private IndustrialEnchanting() {}
    private static StatDefinition nativeStat(int rgb, String key, String unit, int order) {
        return new StatDefinition(0, 100, 0, rgb, "mmcr_extra.enchant." + key, unit, 1, order);
    }

    public static void register(IEventBus bus) { EnchantReload.register(bus); }
    public static boolean isNative(ResourceLocation id) { return NATIVE.containsKey(id); }
    public static EnchantData server() { return server; }
    public static EnchantData client() { return client; }

    /** Register stateless callbacks at setup time. Never capture an in-world object in a callback. */
    public static void registerProvider(Block block, StatProvider value) { bind(PROVIDERS, block, value); }
    public static void registerProvider(BlockEntityType<?> type, StatProvider value) { bind(PROVIDERS, type, value); }
    public static void registerReceiver(Block block, StatReceiver value) { bind(RECEIVERS, block, value); }
    public static void registerReceiver(BlockEntityType<?> type, StatReceiver value) { bind(RECEIVERS, type, value); }

    /** Fixed hardware limit, applied after data and instance rules. Register during common setup. */
    public static void restrictToNative(BlockEntityType<?> type) { NATIVE_ONLY.add(Objects.requireNonNull(type)); }

    private static <V> void bind(Map<Object,V> registry, Object type, V value) {
        if (registry.putIfAbsent(type, Objects.requireNonNull(value)) != null)
            throw new IllegalArgumentException("Duplicate industrial enchantment callback for " + type);
    }

    static boolean dynamic() { return !RECEIVERS.isEmpty() || !PROVIDERS.isEmpty(); }

    static boolean hasReceiver(Block block, @Nullable BlockEntity entity) {
        return block instanceof StatReceiver || RECEIVERS.containsKey(block) || entity != null
                && (entity instanceof StatReceiver || RECEIVERS.containsKey(entity.getType()));
    }

    static boolean dynamicType(Block block) {
        if (PROVIDERS.isEmpty()) return false;
        for (Object type : PROVIDERS.keySet())
            if (type instanceof BlockEntityType<?> be && be.getValidBlocks().contains(block)) return true;
        return false;
    }

    @Nullable static StatProvider provider(Block block) {
        return block instanceof StatProvider p ? p : PROVIDERS.get(block);
    }

    @Nullable static StatProvider provider(BlockEntity entity) {
        return entity instanceof StatProvider p ? p : PROVIDERS.get(entity.getType());
    }

    public static EnchantScan begin(Level level, BlockPos receiver) { return begin(level, receiver, false); }

    /** Resolve each receiver instance, including its current upgrades/mode. No world lookup on a worker. */
    public static EnchantScan begin(Level level, BlockPos receiver, boolean defaultNone) {
        EnchantData data = server;
        if (!(level instanceof ServerLevel world) || !world.getServer().isSameThread()
                || world.isOutsideBuildHeight(receiver)) return EnchantScan.invalid(data);
        var chunk = world.getChunkSource().getChunkNow(receiver.getX() >> 4, receiver.getZ() >> 4);
        if (chunk == null) return EnchantScan.invalid(data);
        BlockState state = chunk.getBlockState(receiver);
        BlockEntity entity = state.hasBlockEntity() ? chunk.getBlockEntities().get(receiver) : null;
        if (state.hasBlockEntity() && (entity == null || entity.isRemoved())) return EnchantScan.invalid(data);
        var policy = data.policy(state, entity == null ? null : entity.getType(), defaultNone);
        var byBlock = state.getBlock() instanceof StatReceiver b ? b : RECEIVERS.get(state.getBlock());
        if (byBlock != null) policy = byBlock.receive(world, receiver, state, entity, policy);
        if (entity != null) {
            var byEntity = entity instanceof StatReceiver e ? e : RECEIVERS.get(entity.getType());
            if (byEntity != null) policy = byEntity.receive(world, receiver, state, entity, policy);
            if (NATIVE_ONLY.contains(entity.getType())) policy = policy.nativeOnly();
        }
        return new EnchantScan(data, world, Objects.requireNonNull(policy));
    }
}
