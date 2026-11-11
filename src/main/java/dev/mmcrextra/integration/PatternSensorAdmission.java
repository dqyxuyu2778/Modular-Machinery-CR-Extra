package dev.mmcrextra.integration;
/** Scoped only to native pattern start planning, never persisted into running recipe state. */
public final class PatternSensorAdmission {
 private static final ThreadLocal<Boolean> ACTIVE=new ThreadLocal<>();
 private PatternSensorAdmission(){}
 public static boolean active(){return Boolean.TRUE.equals(ACTIVE.get());}
 public static Boolean enter(boolean pattern){Boolean previous=ACTIVE.get();if(pattern)ACTIVE.set(true);else ACTIVE.remove();return previous;}
 public static void restore(Boolean previous){if(previous==null)ACTIVE.remove();else ACTIVE.set(previous);}
}
