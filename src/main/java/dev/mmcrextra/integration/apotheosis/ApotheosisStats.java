package dev.mmcrextra.integration.apotheosis;
import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.capability.plan.PlanningReservations;
import cn.howxu.mmcr.internal.runtime.StructureSnapshot;
import org.jetbrains.annotations.Nullable;
import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import dev.mmcrextra.integration.CorePortEntity;
import dev.shadowsoffire.apothic_enchanting.table.EnchantingStatRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import dev.mmcrextra.api.enchant.*;
import dev.mmcrextra.integration.CorePortKind;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.minecraft.resources.ResourceLocation;
import static dev.mmcrextra.api.enchant.IndustrialEnchanting.*;
import java.math.*;
import java.util.*;
/** Native block attributes, aggregated only over the controller's actual rotated structure positions. */
public final class ApotheosisStats {
 public record Reading(boolean valid,int eterna,int arcana,int quanta){
  public double value(ApotheosisStat stat){return switch(stat){case ETERNA->eterna/10.0;case ARCANA->arcana/10.0;case QUANTA->quanta/10.0;};}
  public String details(){return ApotheosisStat.format(eterna/10.0)+";"+ApotheosisStat.format(arcana/10.0)+";"+ApotheosisStat.format(quanta/10.0);}
 }
 record Cached(long tick,long version,Reading reading) {
  boolean matches(long now, StructureSnapshot structure) {
   return !structure.dirty() && tick == now && version == structure.version();
  }
 }
 private static final BigDecimal LIMIT = BigDecimal.valueOf(100);
 private static final Reading EMPTY=new Reading(false,0,0,0);
 // Main thread only. Neither a key's policy nor a frame contains a BE, controller, chunk, or level.
 private static final Map<MachineControllerBlockEntity, Frames> CACHE = new WeakHashMap<>();
 private record Frame(Cached cached, StatSnapshot stats, long dataVersion, boolean dynamic) {}
 private static final Frame INVALID = new Frame(new Cached(Long.MIN_VALUE, -1, EMPTY), StatSnapshot.EMPTY, -1, true);
 private static final class Frames {
  private final Map<ReceiverPolicy, Frame> byPolicy = new HashMap<>();
  private long epoch = Long.MIN_VALUE;
  void check(long tick) {
   // Bound the number of entries retained when a receiver's upgrades/rules change frequently.
   if (tick < epoch || epoch == Long.MIN_VALUE || tick - epoch >= 20) {
    byPolicy.clear();
    epoch = tick;
   }
  }
 }
 private ApotheosisStats(){}

 // A shelf can change while the controller is still clean, including between the two
 // start checks, e.g. in an energy prefetch callback. Group only consecutive checks
 // from the same native pass. Identity of the cached reading separates controllers.
 static final class Check {
  static final PlanningReservations.StateKey<Check> KEY = new PlanningReservations.StateKey<>() {
   public Check create() { return new Check(); }
   public Check copy(Check previous) { return create(); }
  };
  private Cached seen;
  private int lastIndex = -1;
  boolean reuse(Cached current, int index) {
   boolean samePass = current != null && seen == current && index > lastIndex;
   lastIndex = index;
   seen = samePass ? current : null;
   return samePass;
  }
  void remember(Cached current) { seen = current; }
 }

 /** Published by a port's server tick and live checks. Planning workers never dereference the owner. */
 public static final class Probe {
  private final CorePortEntity owner;
  private volatile Frame published = INVALID;

  public Probe(CorePortEntity owner) { this.owner = owner; }
  public void clear() { published = INVALID; }

  /** Read-only view for Jade, diagnostic text and asynchronous plans. */
  public StatSnapshot published() { return current().stats; }
  private Frame current() {
   var frame = published;
   return frame.dataVersion == IndustrialEnchanting.server().version() ? frame : INVALID;
  }

  public StatSnapshot sample() { return observe(false, null).stats; }
  StatSnapshot recheck(@Nullable PlanningContext pass) { return observe(true, pass).stats; }

  private Frame observe(boolean live, @Nullable PlanningContext pass) {
   var server = ServerLifecycleHooks.getCurrentServer();
   if (server == null) return INVALID;
   if (!server.isSameThread()) return current();
   var result = collect(owner, live, pass);
   published = result;
   return result;
  }
 }

 public static Reading read(CorePortEntity port) {
  return port.enchanting == null ? EMPTY : port.enchanting.observe(false, null).cached.reading;
 }

 static Reading recheck(CorePortEntity port, @Nullable PlanningContext pass) {
  return port.enchanting == null ? EMPTY : port.enchanting.observe(true, pass).cached.reading;
 }

 private static Frame collect(CorePortEntity port, boolean live, @Nullable PlanningContext pass) {
  if (port.isRemoved() || !(port.getLevel() instanceof ServerLevel level)) return INVALID;
  var linked = port.linkedControllerPositions();
  if (linked.size() != 1) return INVALID;
  var position = linked.iterator().next();
  var source = level.getChunkSource();
  var chunk = source.getChunkNow(position.getX() >> 4, position.getZ() >> 4);
  if (chunk == null || !level.hasChunkAt(position)
          || !(chunk.getBlockEntities().get(position) instanceof MachineControllerBlockEntity controller)
          || controller.isRemoved() || controller.getLevel() != level) return INVALID;
  var structure = controller.currentStructureSnapshot();
  if (structure.dirty() || !structure.formed() || !structure.structureAreaLoaded() || structure.pattern() == null
          || !structure.pattern().pattern().containsKey(port.getBlockPos().subtract(position))) {
   CACHE.remove(controller);
   return INVALID;
  }

  // Do not share across differing receiver policies, even when two sensors bind the same controller.
  var scan = IndustrialEnchanting.begin(level, port.getBlockPos(), port.portKind == CorePortKind.ENTROPY_SENSOR);
  if (!scan.valid()) return INVALID;
  long tick = level.getGameTime();
  var frames = CACHE.computeIfAbsent(controller, key -> new Frames());
  frames.check(tick);
  var previous = frames.byPolicy.get(scan.policy());
  if (previous != null && (previous.dataVersion != scan.version()
          || previous.cached.version != structure.version())) previous = null;
  var check = pass == null ? null : pass.reservations().state(Check.KEY);
  boolean samePass = check != null && check.reuse(previous == null ? null : previous.cached, pass.requirementIndex());
  // AE's hosted-pattern probe only asks the planner for a quote. Dynamic values may share
  // that quote in this tick alone. A static-only receiver can reuse the clean binding until
  // its next heartbeat. Neither shortcut may authorise either native start fence.
  if (previous != null && reusable(previous.cached.tick, tick, previous.dynamic, live, pass != null, samePass))
   return previous;

  frames.byPolicy.remove(scan.policy());
  boolean nativeStats = scan.supports(ETERNA) || scan.supports(QUANTA) || scan.supports(ARCANA);
  boolean dynamic = nativeStats; // native attributes can be provided by arbitrary world-aware blocks
  var data = IndustrialEnchanting.server();
  var totals = new Totals();
  if (scan.policy().mode() != ReceiverPolicy.Mode.NONE) {
   for (var offset : structure.pattern().pattern().keySet()) {
    BlockPos pos = position.offset(offset);
    int x = pos.getX() >> 4, z = pos.getZ() >> 4;
    if (chunk.getPos().x != x || chunk.getPos().z != z) {
     chunk = source.getChunkNow(x, z);
     if (chunk == null || !level.hasChunkAt(pos)) return INVALID;
    }
    var state = level.isOutsideBuildHeight(pos)
            ? net.minecraft.world.level.block.Blocks.VOID_AIR.defaultBlockState() : chunk.getBlockState(pos);
    boolean candidate = data.mayProvide(state);
    if (candidate || nativeStats && scan.nativeFiltered()) scan.add(pos, state);
    if (!dynamic && candidate && data.hasDynamicProvider(state,
            state.hasBlockEntity() ? chunk.getBlockEntities().get(pos) : null)) dynamic = true;
    if (!scan.valid()) return INVALID;
    if (!nativeStats) continue;
    // Unfiltered: identical native lookup and decimal summation to the old sensor. Filtered:
    // apply per-source permission and signed scaling before the native aggregate and final bounds.
    if (!scan.nativeFiltered()) {
     if (!totals.add(EnchantingStatRegistry.getEterna(state, level, pos),
             EnchantingStatRegistry.getArcana(state, level, pos),
             EnchantingStatRegistry.getQuanta(state, level, pos))) return INVALID;
    } else if (!totals.add(
            scan.acceptsNative(ETERNA) ? scan.nativeContribution(ETERNA, EnchantingStatRegistry.getEterna(state, level, pos)) : 0,
            scan.acceptsNative(ARCANA) ? scan.nativeContribution(ARCANA, EnchantingStatRegistry.getArcana(state, level, pos)) : 0,
            scan.acceptsNative(QUANTA) ? scan.nativeContribution(QUANTA, EnchantingStatRegistry.getQuanta(state, level, pos)) : 0)) return INVALID;
   }
  }
  var raw = totals.reading();
  var stats = scan.finish(raw.eterna / 10D, raw.quanta / 10D, raw.arcana / 10D);
  if (!stats.valid()) return INVALID;
  // Legacy Reading cannot represent individual unsupported values. Never use it for matching.
  var old = stats.supports(ETERNA) && stats.supports(ARCANA) && stats.supports(QUANTA)
          ? new Reading(true, legacy(stats, ETERNA), legacy(stats, ARCANA), legacy(stats, QUANTA)) : EMPTY;
  var cached = new Cached(tick, structure.version(), old);
  var fresh = new Frame(cached, stats, scan.version(), dynamic);
  frames.byPolicy.put(scan.policy(), fresh);
  if (check != null) check.remember(cached);
  return fresh;
 }

 static boolean reusable(long sampled, long now, boolean dynamic, boolean live, boolean start, boolean samePass) {
  if (start) return samePass && sampled == now;
  if (dynamic) return !live && sampled == now;
  return now >= sampled && now - sampled < 20;
 }

 private static int legacy(StatSnapshot stats, ResourceLocation id) {
  return (int)Math.round(stats.value(id) * 10D);
 }

 static final class Totals {
  private BigDecimal eterna = BigDecimal.ZERO, arcana = BigDecimal.ZERO, quanta = BigDecimal.ZERO;

  boolean add(float e, float a, float q) {
   if (!Float.isFinite(e) || !Float.isFinite(a) || !Float.isFinite(q)) return false;
   // Plain casing and air contribute zero. Preserve signed decimal values until the final clamp.
   if (e != 0f) eterna = eterna.add(new BigDecimal(Float.toString(e)));
   if (a != 0f) arcana = arcana.add(new BigDecimal(Float.toString(a)));
   if (q != 0f) quanta = quanta.add(new BigDecimal(Float.toString(q)));
   return true;
  }

  Reading reading() {
   return new Reading(true, tenths(eterna), tenths(arcana), tenths(quanta));
  }
 }

 public static int tenths(BigDecimal total) {
  return total.max(BigDecimal.ZERO).min(LIMIT).setScale(1, RoundingMode.HALF_UP).movePointRight(1).intValueExact();
 }
}
