package dev.muns.opensuboverlay;
// Capture-thread owned; sample coordinates are absolute, not wall-clock time.
final class LiveAudioBuffer {
 static final int RATE=16000,FIRST=RATE*8/10,PREROLL=RATE/2;
 private final float[] ring=new float[RATE*14];
 private long end,onset=-1,closed,next,utterance=1;
 private volatile int interval=RATE/2;
 private volatile boolean speaking;
 long currentId(){return utterance;}
 boolean speaking(){return speaking;}
 void adapt(long inferenceMs){interval=(int)Math.max(RATE/2,Math.min(RATE*2,inferenceMs*RATE*2/1000));}
 void append(float[] samples){for(float s:samples){ring[(int)(end%ring.length)]=s;end++;}}
 void completed(long frame){closed=Math.max(closed,frame);onset=-1;utterance++;}
 Snapshot observe(boolean speech){
  speaking=speech;
  if(!speech)return null;
  if(onset<0){onset=end;next=end+FIRST;}
  if(end<next)return null;
  next=end+interval;
  long start=Math.max(Math.max(closed,end-ring.length),Math.max(0,onset-PREROLL));
  float[] a=new float[(int)(end-start)];for(int i=0;i<a.length;i++)a[i]=ring[(int)((start+i)%ring.length)];
  return new Snapshot(utterance,start,end,a);
 }
 static final class Snapshot {final long id,start,end;final float[] audio;Snapshot(long id,long s,long e,float[] a){this.id=id;start=s;end=e;audio=a;}}
}
