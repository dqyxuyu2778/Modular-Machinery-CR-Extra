package dev.mmcrextra.integration.world;
import java.util.function.Supplier;
/** Game ticks, never wall-clock or day time; setting /time cannot force extra samples. */
public final class WorldSensorCache {
 public static final long INTERVAL=6000;
 private WorldSensorReading reading;
 private long sampledAt;
 public WorldSensorReading reading(){return reading;}
 public boolean update(long gameTime,Supplier<WorldSensorReading> sample){
  if(reading!=null&&gameTime>=sampledAt&&gameTime-sampledAt<INTERVAL)return false;
  reading=java.util.Objects.requireNonNull(sample.get());sampledAt=gameTime;return true;
 }
}
