package dev.muns.opensuboverlay;
import java.util.Arrays;
// Owned by the capture thread. Absolute sample numbers survive wraparound.
final class LiveAudioBuffer {
 static final int RATE=16000, FIRST=RATE*3/2, PREROLL=RATE/2;
 private final float[] ring=new float[RATE*14];
 private long end, onset=-1, closed;
 private boolean requested;
 void append(float[] samples){for(float s:samples){ring[(int)(end%ring.length)]=s;end++;}}
 void completed(long frame){closed=Math.max(closed,frame);onset=-1;requested=false;}
 Snapshot observe(boolean speech){
  if(!speech){onset=-1;requested=false;return null;}
  if(onset<0)onset=end;
  if(requested||end-onset<FIRST)return null;
  requested=true;
  long start=Math.max(Math.max(closed,end-ring.length),Math.max(0,onset-PREROLL));
  return new Snapshot(start,end,copy(start,end));
 }
 private float[] copy(long start,long stop){float[] a=new float[(int)(stop-start)];for(int i=0;i<a.length;i++)a[i]=ring[(int)((start+i)%ring.length)];return a;}
 static final class Snapshot {final long start,end;final float[] audio;Snapshot(long s,long e,float[] a){start=s;end=e;audio=a;}}
}
