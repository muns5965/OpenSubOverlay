package dev.muns.opensuboverlay;
// Capture-thread owned; sample coordinates are absolute, not wall-clock time.
final class LiveAudioBuffer {
 static final int RATE=16000,PREROLL=RATE/2;
 // Samples between the start reported by Silero in sherpa-onnx and its detection.
 static final int DETECTION_LAG=2*512+RATE*12/100;
 private final float[] ring=new float[RATE*14];private final int first,minimum;
 private long end,onset=-1,closed,next,last=-1,utterance=1;
 private volatile int interval;
 private volatile boolean speaking;
 LiveAudioBuffer(){this(800,500);}
 LiveAudioBuffer(int firstMs,int intervalMs){first=RATE/1000*firstMs;minimum=RATE/1000*intervalMs;interval=minimum;}
 long currentId(){return utterance;}
 boolean speaking(){return speaking;}
 void adapt(long inferenceMs){interval=(int)Math.max(minimum,Math.min(RATE*2,inferenceMs*RATE*2/1000));}
 void append(float[] samples){for(float s:samples){ring[(int)(end%ring.length)]=s;end++;}}
 void completed(long frame){closed=Math.max(closed,frame);onset=-1;utterance++;}
 Snapshot observe(boolean speech){return observe(speech,false,false);}
 // pauseStarted: a short silence began while the main VAD still holds the utterance open.
 // During that pause no periodic partial starts, so an imminent final is not kept waiting.
 Snapshot observe(boolean speech,boolean paused,boolean pauseStarted){
  speaking=speech;
  if(!speech)return null;
  if(onset<0){onset=end;next=end+first;last=-1;}
  if(pauseStarted){if(end==last)return null;}
  else if(paused||end<next)return null;
  next=end+interval;last=end;
  long start=Math.max(Math.max(closed,end-ring.length),Math.max(0,onset-PREROLL));
  float[] a=new float[(int)(end-start)];for(int i=0;i<a.length;i++)a[i]=ring[(int)((start+i)%ring.length)];
  return new Snapshot(utterance,start,end,a,Math.max(closed,onset-DETECTION_LAG),pauseStarted);
 }
 static final class Snapshot {final long id,start,end,speechStart;final float[] audio;final boolean pause;Snapshot(long id,long s,long e,float[] a,long speechStart,boolean pause){this.id=id;start=s;end=e;audio=a;this.speechStart=speechStart;this.pause=pause;}}
}
