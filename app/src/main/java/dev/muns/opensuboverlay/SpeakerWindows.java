package dev.muns.opensuboverlay;
import java.util.*;
// Sherpa-ONNX 1.12.14 diarization can corrupt memory when audio is longer than one
// 10 s model window (fixed upstream in 1.12.39 / 1.13.1). Callers must therefore pass at
// most WINDOW samples per call; overlapping windows are joined here. Turn = {start,end,speaker}.
final class SpeakerWindows {
 static final int WINDOW=160000;
 static List<Integer> starts(int length){List<Integer> r=new ArrayList<>();r.add(0);for(int end=WINDOW;end<length;){int s=Math.min(end-WINDOW/4,length-WINDOW);r.add(s);end=s+WINDOW;}return r;}
 // base covers [0,cut); next covers [offset,...) in its own coordinates and local ids.
 static List<int[]> join(List<int[]> base,int cut,List<int[]> next,int offset){
  Map<Long,Integer> votes=new HashMap<>();int max=-1;for(int[] b:base)max=Math.max(max,b[2]);
  for(int[] b:base)for(int[] n:next){int o=Math.min(Math.min(b[1],cut),n[1]+offset)-Math.max(b[0],n[0]+offset);if(o>0)votes.merge(((long)n[2]<<32)|b[2],o,Integer::sum);}
  List<Map.Entry<Long,Integer>> order=new ArrayList<>(votes.entrySet());order.sort((x,y)->y.getValue()!=x.getValue().intValue()?Integer.compare(y.getValue(),x.getValue()):Long.compare(x.getKey(),y.getKey()));
  Map<Integer,Integer> map=new HashMap<>();Set<Integer> used=new HashSet<>();
  for(Map.Entry<Long,Integer> e:order){int from=(int)(e.getKey()>>32),to=(int)(long)e.getKey();if(!map.containsKey(from)&&used.add(to))map.put(from,to);}
  List<int[]> out=new ArrayList<>();for(int[] b:base)if(b[0]<cut)out.add(new int[]{b[0],Math.min(cut,b[1]),b[2]});
  for(int[] n:next){int s=Math.max(cut,n[0]+offset),e=n[1]+offset;if(e<=s)continue;Integer id=map.get(n[2]);if(id==null){id=++max;map.put(n[2],id);}
   int[] last=out.isEmpty()?null:out.get(out.size()-1);if(last!=null&&last[2]==id&&last[1]>=s)last[1]=Math.max(last[1],e);else out.add(new int[]{s,e,id});}
  return out;
 }
}
