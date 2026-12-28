package dev.muns.opensuboverlay;
import java.util.*;
// Capture-thread owned. Speech that is still running at the length limit is cut at its quietest
// 100 ms instead of at the current sample; the rest is carried into the next utterance.
final class QuietSplit {
 static final int LOOKBACK=16000*3,EDGE=3200,MINIMUM=16000*4,JOIN=8000;
 static final class Piece{final float[] audio;final long start,vadStart,end;final String cut;Piece(float[] a,long s,long v,long e,String c){audio=a;start=s;vadStart=v;end=e;cut=c;}}
 private Piece tail;
 boolean pending(){return tail!=null;}
 long tailStart(){return tail.start;}
 // Sample index of the cut, or the length if the audio is too short to be cut.
 static int cut(float[] a){
  if(a.length<=MINIMUM)return a.length;
  int lo=a.length-LOOKBACK,hi=a.length-EDGE,step=160,window=1600,best=lo;double min=Double.POSITIVE_INFINITY;
  for(int i=lo;i+window<=hi;i+=step){double e=0;for(int j=i;j<i+window;j++)e+=a[j]*(double)a[j];if(e<min){min=e;best=i;}}
  return best+window/2;
 }
 List<Piece> add(Piece p,boolean limit,PreRoll ring){
  List<Piece> out=new ArrayList<>();
  if(tail!=null){if(p.vadStart-tail.end<=JOIN)p=new Piece(ring.extend(p.audio,p.start,tail.start),tail.start,tail.start,p.end,p.cut);else out.add(tail);tail=null;}
  int at=limit?cut(p.audio):p.audio.length;
  if(at<p.audio.length){long c=p.start+at;tail=new Piece(Arrays.copyOfRange(p.audio,at,p.audio.length),c,c,p.end,"tail");p=new Piece(Arrays.copyOf(p.audio,at),p.start,Math.min(p.vadStart,c),c,"quiet");}
  out.add(p);return out;
 }
 // Call only while no speech is detected. The speaker stopped right after the cut: the rest becomes an utterance of its own.
 Piece expire(long now){return tail!=null&&now-tail.end>JOIN?finish():null;}
 Piece finish(){Piece p=tail;tail=null;return p;}
}
