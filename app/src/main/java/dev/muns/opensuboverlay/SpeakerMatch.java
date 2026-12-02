package dev.muns.opensuboverlay;
import java.util.*;
final class SpeakerMatch {
 static final class Result{
  final int id;final double coverage,dominance;
  Result(int id,double coverage,double dominance){this.id=id;this.coverage=coverage;this.dominance=dominance;}
 }
 static Result measure(long start,long end,int[] starts,int[] ends,int[] ids){
  if(end<=start)return new Result(-1,0,0);
  // SpeakerSplitter supplies non-overlapping intervals. Unknown intervals are not votes.
  Map<Integer,Long> votes=new HashMap<>();long known=0;
  for(int i=0;i<ids.length;i++){if(ids[i]<0)continue;long overlap=Math.max(0,Math.min(end,ends[i])-Math.max(start,starts[i]));if(overlap>0){known+=overlap;votes.put(ids[i],votes.getOrDefault(ids[i],0L)+overlap);}}
  int best=-1;long max=0,second=0;for(Map.Entry<Integer,Long> e:votes.entrySet()){long v=e.getValue();if(v>max){second=max;max=v;best=e.getKey();}else second=Math.max(second,v);}
  double coverage=Math.min(1,known/(double)(end-start)),dominance=known==0?0:max/(double)known;
  // Experimental thresholds, not calibrated speaker probabilities.
  return new Result(coverage>=.4&&dominance>=.65&&max>second?best:-1,coverage,dominance);
 }
 static int assign(long start,long end,int[] starts,int[] ends,int[] ids){return measure(start,end,starts,ends,ids).id;}
}
