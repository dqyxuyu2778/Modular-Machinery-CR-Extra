package dev.mmcrextra.integration.world;
public enum WorldSensorKind {
 WEATHER("weather"), DIMENSION("dimension"), MOON_PHASE("moon_phase"), TIME("time");
 private final String key;
 WorldSensorKind(String key){this.key=key;}
 public String key(){return key;}
 public static WorldSensorKind fromKey(String key){for(var k:values())if(k.key.equals(key))return k;throw new IllegalArgumentException("Unknown world sensor: "+key);}
}
