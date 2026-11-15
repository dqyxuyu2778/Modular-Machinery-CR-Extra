package dev.mmcrextra.batch;
/** Batch duration arithmetic, following MMCE Complement's maximum-time semantics. */
public final class BatchMath {
 public static final int MAX_FACTOR=1024,MAX_TIME=72000;
 private BatchMath(){}
 public static int factor(double duration,int time){
  if(!Double.isFinite(duration)||duration<=0||time<=duration)return 1;
  return (int)Math.max(1,Math.min(MAX_FACTOR,Math.floor((time+Math.max(1e-9,time*1e-7))/duration)));
 }
 public static long multiply(long value,int factor){return value>Long.MAX_VALUE/factor?Long.MAX_VALUE:value*factor;}
 public static int duration(double base,long actual,long parallel,int limit){
  long batches=Math.min(limit,1+(Math.max(1,actual)-1)/Math.max(1,parallel));
  return (int)Math.max(1,Math.min(Integer.MAX_VALUE,Math.ceil(base*batches-Math.max(1e-9,base*batches*1e-7))));
 }
}
