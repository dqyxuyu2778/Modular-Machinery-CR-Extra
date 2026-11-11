package dev.mmcrextra.integration.apotheosis;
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
 private record Cached(long tick,long version,Reading reading){}
 private static final Reading EMPTY=new Reading(false,0,0,0);
 private static final Map<MachineControllerBlockEntity,Cached> CACHE=new WeakHashMap<>();
 private ApotheosisStats(){}
 public static Reading read(CorePortEntity port){
  if(!(port.getLevel() instanceof ServerLevel level)||port.linkedControllerPositions().size()!=1)return EMPTY;
  var position=port.linkedControllerPositions().iterator().next();
  if(!level.hasChunkAt(position)||!(level.getBlockEntity(position) instanceof MachineControllerBlockEntity controller))return EMPTY;
  var structure=controller.currentStructureSnapshot();
  if(!structure.formed()||!structure.structureAreaLoaded()||structure.pattern()==null||!structure.pattern().pattern().containsKey(port.getBlockPos().subtract(position)))return EMPTY;
  var cached=CACHE.get(controller);long tick=level.getGameTime();
  if(cached!=null&&cached.tick==tick&&cached.version==structure.version())return cached.reading;
  BigDecimal eterna=BigDecimal.ZERO,arcana=BigDecimal.ZERO,quanta=BigDecimal.ZERO;
  for(var offset:structure.pattern().pattern().keySet()){
   BlockPos pos=position.offset(offset);if(!level.hasChunkAt(pos))return EMPTY;
   var state=level.getBlockState(pos);
   float e=EnchantingStatRegistry.getEterna(state,level,pos),a=EnchantingStatRegistry.getArcana(state,level,pos),q=EnchantingStatRegistry.getQuanta(state,level,pos);
   if(!Float.isFinite(e)||!Float.isFinite(a)||!Float.isFinite(q))return EMPTY;
   // Keep signed values and native decimal precision until the final sum. Do not apply shelf maxEterna.
   eterna=eterna.add(new BigDecimal(Float.toString(e)));arcana=arcana.add(new BigDecimal(Float.toString(a)));quanta=quanta.add(new BigDecimal(Float.toString(q)));
  }
  var result=new Reading(true,tenths(eterna),tenths(arcana),tenths(quanta));CACHE.put(controller,new Cached(tick,structure.version(),result));return result;
 }
 public static int tenths(BigDecimal total){return total.max(BigDecimal.ZERO).min(BigDecimal.valueOf(100)).setScale(1,RoundingMode.HALF_UP).movePointRight(1).intValueExact();}
}
