package dev.mmcrextra.integration.world;
import dev.mmcrextra.integration.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
/** Read-only MMCR port; all four families use the same sampling interval. */
public final class WorldSensorPort extends CorePortEntity {
 private final WorldSensorCache cache=new WorldSensorCache();
 public WorldSensorPort(BlockPos pos,BlockState state,CorePortKind kind){super(pos,state,kind);}
 public WorldSensorReading reading(){return cache.reading();}
 @Override public void tickCore(){refreshSensors();}
 @Override public void refreshSensors(){
  var before=cache.reading();
  if(level instanceof ServerLevel world&&cache.update(world.getGameTime(),()->new WorldSensorReading(
   world.isThundering()?"thunder":world.isRaining()?"rain":"clear",world.dimension().location().toString(),
   world.getMoonPhase(),(int)Math.floorMod(world.getDayTime(),24000L)))) {
   var kind = WorldSensorKind.fromKey(portKind.family());
   if (before == null || !java.util.Objects.equals(before.value(kind), reading().value(kind))) signalChanged();
  }
 }
 @Override public String details(){var r=reading();return r==null?"":r.value(WorldSensorKind.fromKey(portKind.family()));}
 @Override public String status(){return reading()==null?"sampling":"ready";}
}
