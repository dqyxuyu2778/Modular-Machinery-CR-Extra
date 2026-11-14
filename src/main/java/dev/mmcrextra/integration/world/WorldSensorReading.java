package dev.mmcrextra.integration.world;
/** Immutable sample shared by recipe validation, menu and Jade. */
public record WorldSensorReading(String weather,String dimension,int moonPhase,int time) {
 public WorldSensorReading {
  if(!java.util.Set.of("clear","rain","thunder").contains(weather))throw new IllegalArgumentException("Invalid weather");
  if(dimension==null||dimension.isBlank()||moonPhase<0||moonPhase>7||time<0||time>=24000)throw new IllegalArgumentException("Invalid world reading");
 }
 public String value(WorldSensorKind kind){return switch(kind){case WEATHER->weather;case DIMENSION->dimension;case MOON_PHASE->Integer.toString(moonPhase);case TIME->Integer.toString(time);};}
 public boolean matches(WorldSensorKind kind,java.util.List<String> values,int min,int max){
  return kind==WorldSensorKind.TIME?timeInRange(time,min,max):values.contains(value(kind));
 }
 /** Inclusive bounds. min > max represents a window that crosses midnight. */
 public static boolean timeInRange(int time,int min,int max){return min<=max?time>=min&&time<=max:time>=min||time<=max;}
}
