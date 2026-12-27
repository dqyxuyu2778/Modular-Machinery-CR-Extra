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
 private static final Map<MachineControllerBlockEntity,Cached> CACHE=new WeakHashMap<>();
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

 public static Reading read(CorePortEntity port) {
  return read(port, false, null);
 }

 static Reading recheck(CorePortEntity port, @Nullable PlanningContext pass) {
  return read(port, true, pass);
 }

 private static Reading read(CorePortEntity port, boolean live, @Nullable PlanningContext pass) {
  if (port.isRemoved() || !(port.getLevel() instanceof ServerLevel level)) return EMPTY;
  var linked = port.linkedControllerPositions();
  if (linked.size() != 1) return EMPTY;
  var position = linked.iterator().next();
  var source = level.getChunkSource();
  var chunk = source.getChunkNow(position.getX() >> 4, position.getZ() >> 4);
  if (chunk == null || !level.hasChunkAt(position)
          || !(chunk.getBlockEntities().get(position) instanceof MachineControllerBlockEntity controller)
          || controller.isRemoved() || controller.getLevel() != level) return EMPTY;
  var structure = controller.currentStructureSnapshot();
  // A chunk transition dirties the snapshot before MMCR advances its binding version.
  // Evict even on failed scans: a later clean read in the same tick must start fresh.
  var cached = structure.dirty() ? CACHE.remove(controller) : CACHE.get(controller);
  if (!structure.formed() || !structure.structureAreaLoaded() || structure.pattern() == null
          || !structure.pattern().pattern().containsKey(port.getBlockPos().subtract(position))) return EMPTY;

  // All sensors sharing this live controller share a single decimal scan for this tick and binding.
  long tick = level.getGameTime();
  var check = pass == null ? null : pass.reservations().state(Check.KEY);
  boolean reusable = !live || check != null && check.reuse(cached, pass.requirementIndex());
  if (reusable && cached != null && cached.matches(tick, structure)) return cached.reading;
  if (cached != null && live) CACHE.remove(controller);
  var totals = new Totals();
  for (var offset : structure.pattern().pattern().keySet()) {
   BlockPos pos = position.offset(offset);
   int x = pos.getX() >> 4, z = pos.getZ() >> 4;
   if (chunk.getPos().x != x || chunk.getPos().z != z) {
    chunk = source.getChunkNow(x, z);
    if (chunk == null || !level.hasChunkAt(pos)) return EMPTY;
   }
   var state = level.isOutsideBuildHeight(pos)
           ? net.minecraft.world.level.block.Blocks.VOID_AIR.defaultBlockState() : chunk.getBlockState(pos);
   if (!totals.add(EnchantingStatRegistry.getEterna(state, level, pos),
           EnchantingStatRegistry.getArcana(state, level, pos),
           EnchantingStatRegistry.getQuanta(state, level, pos))) return EMPTY;
  }
  var result = totals.reading();
  if (!structure.dirty()) {
   var fresh = new Cached(tick, structure.version(), result);
   CACHE.put(controller, fresh);
   if (check != null) check.remember(fresh);
  }
  return result;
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
