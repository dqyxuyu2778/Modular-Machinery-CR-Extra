package dev.mmcrextra.integration.cei;

import com.google.common.collect.MapMaker;
import com.simibubi.create.api.event.BlockEntityBehaviourEvent;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.mmcrextra.api.enchant.EnchantData;
import dev.mmcrextra.api.enchant.IndustrialEnchanting;
import dev.mmcrextra.api.enchant.NativeShelfScanner;
import dev.mmcrextra.api.enchant.StatRequirements;
import dev.mmcrextra.api.enchant.StatSnapshot;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import dev.shadowsoffire.apothic_enchanting.table.infusion.InfusionRecipe;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfuserBlockEntity;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfusingRecipe;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfusionStats;
import plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.registry.CEIABlockEntities;

/** An extra Create behaviour on the industrial infuser only. Never attached to enchanting tables. */
public final class InfusionEnvironment extends BlockEntityBehaviour {
    public static final BehaviourType<InfusionEnvironment> TYPE = new BehaviourType<>("mmcr_extra:infusion_environment");
    private static final String VIEW = "MMCRExtraInfusion";
    private static final String DISPLAY = "MMCRExtraInfusionRecipe";
    // CEI caches both recipe types as holders but passes only raw recipes into process().
    // Identity keys keep equal-looking alternatives separate; neither reload nor disconnect
    // can leave an old recipe alive because of the reverse lookup.
    private static final Map<Recipe<?>, ResourceLocation> IDS = new MapMaker().weakKeys().makeMap();

    private final InfusionSelection selection = new InfusionSelection();
    private StatSnapshot snapshot = StatSnapshot.EMPTY;
    private EnchantmentTableStats lastStats = EnchantmentTableStats.INVALID;
    private @Nullable ResourceLocation displayRecipe;
    private long sampled = Long.MIN_VALUE;
    private long version = Long.MIN_VALUE;
    private boolean filtered;
    private @Nullable InfusionGoggles goggles;

    public static void register(IEventBus bus) {
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(ResourceLocation.parse("create_enchantment_industry:infuser"))) return;
            var type = CEIABlockEntities.INFUSER.get();
            IndustrialEnchanting.restrictToNative(type);
            NeoForge.EVENT_BUS.addListener((BlockEntityBehaviourEvent attached) ->
                    attached.forType(type, be -> attached.attach(new InfusionEnvironment(be))));
        }));
    }

    public static void remember(List<? extends RecipeHolder<?>> holders) {
        for (var holder : holders) IDS.put(holder.value(), holder.id());
    }

    private InfusionEnvironment(InfuserBlockEntity infuser) {
        super(infuser);
        setLazyTickRate(19); // Create's counter decrements through zero, once per 20 game ticks.
    }

    @Override public BehaviourType<?> getType() { return TYPE; }

    public StatSnapshot snapshot() { return snapshot; }

    private InfuserBlockEntity machine() { return (InfuserBlockEntity) blockEntity; }

    // Other receivers' custom stats alone must not replace CEI's native poll or wake its basin.
    private static boolean configured(EnchantData data, InfuserBlockEntity infuser) {
        return data.hasInfusions() || data.mayHaveReceiver(infuser.getBlockState(), infuser);
    }

    public boolean enabled() {
        return getWorld() instanceof ServerLevel && configured(IndustrialEnchanting.server(), machine());
    }

    @Override public void initialize() {
        lazyTick();
    }

    @Override public void lazyTick() {
        if (!(getWorld() instanceof ServerLevel)) return;
        if (enabled()) {
            if (getWorld().getGameTime() != sampled || IndustrialEnchanting.server().version() != version)
                refresh(getPos().below(), false);
        } else if (version != Long.MIN_VALUE) {
            // A reload removed the last provider/filter. Never leave previously filtered native
            // values on the infuser. CEI resumes its own clock and requires no additional polls.
            if (filtered) refresh(getPos().below(), false);
            snapshot = StatSnapshot.EMPTY;
            lastStats = EnchantmentTableStats.INVALID;
            version = Long.MIN_VALUE;
            filtered = false;
            displayRecipe = null;
            machine().basinChecker.scheduleUpdate();
            blockEntity.sendData();
        }
    }

    // Called from CEI's own 200-tick poll. Preserve its change detection and its sendData call.
    public EnchantmentTableStats nativePoll(BlockPos center) {
        if (sampled == getWorld().getGameTime() && version == IndustrialEnchanting.server().version())
            return lastStats;
        return refresh(center, true);
    }

    private EnchantmentTableStats refresh(BlockPos center, boolean nativePoll) {
        var data = IndustrialEnchanting.server();
        var reading = NativeShelfScanner.scan(getWorld(), getPos(), center);
        var nativeStats = lastStats = reading.nativeStats();
        var infuser = machine();
        boolean newRevision = version != data.version();
        boolean changed = !snapshot.equals(reading.snapshot());
        // A partial footprint must not turn a restrictive receiver into an unrestricted one.
        boolean nextFilter = reading.snapshot().valid() ? reading.nativeFiltered()
                : filtered || IndustrialEnchanting.begin(getWorld(), getPos()).nativeFiltered();
        boolean replaceNative = filtered || nextFilter;
        boolean nativeChanged = infuser.infusionStats.eterna() != nativeStats.tableEterna()
                || infuser.infusionStats.quanta() != nativeStats.quanta()
                || infuser.infusionStats.arcana() != nativeStats.arcana();
        version = data.version();
        sampled = getWorld().getGameTime();
        snapshot = reading.snapshot();
        filtered = nextFilter;
        // Unfiltered machines never acquire ordinary stats earlier than CEI would give them.
        if (!nativePoll && replaceNative && nativeChanged) {
            infuser.setInfusionStats(new InfusionStats(nativeStats.tableEterna(), nativeStats.quanta(), nativeStats.arcana()));
            changed = true;
        }
        if (!(nativePoll && nativeChanged)) {
            if ((changed || newRevision) && (replaceNative || data.hasInfusions() || selection.restricted()))
                infuser.basinChecker.scheduleUpdate();
            if (changed) infuser.sendData();
        }
        return nativeStats;
    }

    @Nullable private ResourceLocation id(Recipe<?> recipe, EnchantData data) {
        var id = IDS.get(recipe);
        if (id != null) return id;
        // A third-party caller may call InfusingRecipe.match/apply directly, without filling
        // CEI's cache. Only probe the IDs which actually have attached industrial requirements.
        for (var key : data.infusions().keySet()) {
            var holder = getWorld().getRecipeManager().byKey(key);
            if (holder.isPresent() && holder.get().value() == recipe) {
                IDS.put(recipe, key);
                return key;
            }
        }
        return null;
    }

    public void selected(List<Recipe<?>> matches) {
        if (!(getWorld() instanceof ServerLevel)) return;
        var data = IndustrialEnchanting.server();
        if (!configured(data, machine()) && !selection.restricted()) return;
        var first = matches.isEmpty() ? null : id(matches.getFirst(), data);
        boolean configured = first != null && !data.infusion(first).isEmpty();
        if (selection.selected(first, configured, configured || filtered, data.version())) {
            displayRecipe = selection.indicated();
            blockEntity.sendData();
        }
    }

    public static boolean mayStart(InfuserBlockEntity infuser, Recipe<?> recipe) {
        if (!(infuser.getLevel() instanceof ServerLevel)) return true;
        var data = IndustrialEnchanting.server();
        if (!configured(data, infuser)) return true;
        var current = infuser.getBehaviour(TYPE);
        return current != null && current.check(recipe, data, false);
    }

    public static boolean mayCommit(InfuserBlockEntity infuser, Recipe<?> recipe) {
        if (!(infuser.getLevel() instanceof ServerLevel)) return true;
        var data = IndustrialEnchanting.server();
        var current = infuser.getBehaviour(TYPE);
        boolean enabled = configured(data, infuser);
        if (current == null) return !enabled;
        if (!enabled && !current.selection.restricted()) return true;
        return current.check(recipe, data, true);
    }

    private boolean check(Recipe<?> recipe, EnchantData data, boolean payment) {
        var id = id(recipe, data);
        var requirements = id == null ? StatRequirements.EMPTY : data.infusion(id);
        if (payment && !selection.stillCurrent(id, filtered || !requirements.isEmpty(), data.version())) return false;

        // A catalogue may exist solely for other machines. A legacy recipe on an unfiltered
        // infuser needs no extra payment scan. Keep reload fences and per-instance rules live.
        if (requirements.isEmpty() && !filtered && !selection.restricted()
                && !data.mayHaveReceiver(blockEntity.getBlockState(), blockEntity)) return true;

        // Strongly guard a same-ID replacement during a reload, including a first-time sidecar.
        if (payment && id != null) {
            var current = getWorld().getRecipeManager().byKey(id);
            if (current.isEmpty() || current.get().value() != recipe) return false;
        }

        // A failed reading is retried on the next lazy tick, never by scanning per candidate.
        // Refresh at most once per candidate pass and check again at the actual commit boundary,
        // including transitions from an unrestricted to a restricted per-instance receiver.
        // The continuation probe runs immediately after the previous basin extraction. A
        // receiver can depend on that inventory; don't reuse the pre-payment view for it.
        if (payment || machine().running || version != data.version() || (sampled != getWorld().getGameTime()
                && (filtered || !requirements.isEmpty()) && requirements.matches(snapshot)
                && (!filtered || acceptsNative(recipe)))) refresh(getPos().below(), false);
        if (filtered && !acceptsNative(recipe)) return false;
        if (requirements.isEmpty()) return true;
        return payment ? requirements.matches(snapshot) : selection.candidate(id, requirements, snapshot);
    }

    private boolean acceptsNative(Recipe<?> recipe) {
        if (!snapshot.valid()) return false;
        // CEI 2.5.4b stores all three numeric minima. Apothic 1.6.4 decodes an absent
        // minimum as 0 (indistinguishable from an explicit 0) and NO_MAX as -1. Keep these
        // legacy defaults unconstrained. An explicit industrial sidecar, even min:0 or
        // exact:0, always passes through StatRequirements.matches and requires support.
        if (recipe instanceof InfusingRecipe cei) {
            var min = cei.getParams().getStats();
            return nativeBound(IndustrialEnchanting.ETERNA, min.eterna(), -1)
                    && nativeBound(IndustrialEnchanting.QUANTA, min.quanta(), -1)
                    && nativeBound(IndustrialEnchanting.ARCANA, min.arcana(), -1);
        }
        if (recipe instanceof InfusionRecipe apothic) {
            var min = apothic.getRequirements();
            var max = apothic.getMaxRequirements();
            return nativeBound(IndustrialEnchanting.ETERNA, min.eterna(), max.eterna())
                    && nativeBound(IndustrialEnchanting.QUANTA, min.quanta(), max.quanta())
                    && nativeBound(IndustrialEnchanting.ARCANA, min.arcana(), max.arcana());
        }
        return true;
    }

    private boolean nativeBound(ResourceLocation key, float min, float max) {
        // CEI caps its own compatibility maximum; do not change that behaviour. We only
        // require support if a bound is present and leave all industrial maxima strict.
        return min <= 0 && max < 0 || snapshot.supports(key) && (float) snapshot.value(key) >= min;
    }

    @Override public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (!clientPacket) return;
        if (snapshot.valid()) tag.put(VIEW, snapshot.save());
        if (displayRecipe != null) tag.putString(DISPLAY, displayRecipe.toString());
    }

    @Override public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (!clientPacket) return;
        snapshot = StatSnapshot.load(tag.getCompound(VIEW));
        displayRecipe = tag.contains(DISPLAY) ? ResourceLocation.tryParse(tag.getString(DISPLAY)) : null;
    }

    public boolean showNativeLine() {
        // A stricter native recipe range has its own live value. Never append it to CEI's
        // cached value for the same stat, which can still be waiting on its 200-tick poll.
        return !snapshot.valid() || (displayRecipe == null && snapshot.supports(IndustrialEnchanting.ETERNA)
                && snapshot.supports(IndustrialEnchanting.QUANTA) && snapshot.supports(IndustrialEnchanting.ARCANA));
    }

    public void addGoggles(List<Component> tooltip, boolean nativeLine) {
        if (!snapshot.valid()) return;
        if (goggles == null) goggles = new InfusionGoggles();
        goggles.append(tooltip, snapshot, displayRecipe, nativeLine);
    }
}
