package dev.muns.opensuboverlay;
import java.util.*;
// Mean and nearest-rank 95th percentile over the most recent samples.
final class LatencyStats {
 private static final int MAX=5000;private final ArrayDeque<Long> values=new ArrayDeque<>();
 synchronized void add(long ms){if(values.size()==MAX)values.removeFirst();values.addLast(Math.max(0,ms));}
 synchronized int count(){return values.size();}
 synchronized long mean(){long sum=0;for(long v:values)sum+=v;return values.isEmpty()?-1:Math.round(sum/(double)values.size());}
 private synchronized long rank(double q){if(values.isEmpty())return -1;Long[] a=values.toArray(new Long[0]);Arrays.sort(a);return a[(int)Math.ceil(a.length*q)-1];}
 long p50(){return rank(.5);}
 long p95(){return rank(.95);}
 public String toString(){return count()==0?"없음":"평균 "+mean()+"ms / 중앙 "+p50()+"ms / 상위95% "+p95()+"ms (n="+count()+")";}
}
