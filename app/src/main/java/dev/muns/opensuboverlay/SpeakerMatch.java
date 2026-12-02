package dev.muns.opensuboverlay;
import java.util.*;
final class SpeakerMatch {
 static int assign(long start,long end,int[] starts,int[] ends,int[] ids){
  if(end<=start)return -1;Map<Integer,Long> votes=new HashMap<>();for(int i=0;i<ids.length;i++){if(ids[i]<0)continue;long overlap=Math.max(0,Math.min(end,ends[i])-Math.max(start,starts[i]));if(overlap>0)votes.put(ids[i],votes.getOrDefault(ids[i],0L)+overlap);}
  int best=-1;long max=0,second=0;for(Map.Entry<Integer,Long> e:votes.entrySet()){long v=e.getValue();if(v>max){second=max;max=v;best=e.getKey();}else second=Math.max(second,v);}
  return max*2>=end-start&&max>second?best:-1;
 }
}
