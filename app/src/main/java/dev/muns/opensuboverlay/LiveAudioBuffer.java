package dev.muns.opensuboverlay;
// Capture-thread owned; sample coordinates are absolute, not wall-clock time.
// The decoder only reads the volatile fields through blocked()/adapt()/captioned().
final class LiveAudioBuffer {
 static final int RATE=16000,PREROLL=RATE/2,LONG=RATE*6,LONG_INTERVAL=RATE*8/10;
 // Samples between the start reported by Silero in sherpa-onnx and its detection.
 static final int DETECTION_LAG=2*512+RATE*12/100;
 private final float[] ring=new float[RATE*14];private final int first,minimum,maximum;private final boolean optimize;
 private long end,onset=-1,closed,next,last=-1,utterance=1;
 // Two independent causes: a pause ends when speech resumes, the length limit only with the next utterance.
 private boolean lengthLimited,exceptionUsed,carried;
 private volatile int interval;private volatile long captionedId,blockedId=-1;
 private volatile boolean speaking;private volatile int pauseSuppressed,lengthSuppressed;
 LiveAudioBuffer(){this(800,500);}
 LiveAudioBuffer(int firstMs,int intervalMs){this(firstMs,intervalMs,false,10);}
 LiveAudioBuffer(int firstMs,int intervalMs,boolean optimize,int maxSpeechSeconds){first=RATE/1000*firstMs;minimum=RATE/1000*intervalMs;interval=minimum;this.optimize=optimize;maximum=RATE*maxSpeechSeconds;}
 long currentId(){return utterance;}
 boolean speaking(){return speaking;}
 int pauseSuppressed(){return pauseSuppressed;}
 int lengthSuppressed(){return lengthSuppressed;}
 void adapt(long inferenceMs){interval=(int)Math.max(minimum,Math.min(RATE*2,inferenceMs*RATE*2/1000));}
 // Only for text with letters or digits: empty or punctuation-only results are not a caption.
 void captioned(long id){captionedId=Math.max(captionedId,id);}
 // Waiting requests of this utterance are obsolete; checked again right before inference.
 boolean blocked(long id){return optimize&&blockedId==id;}
 void append(float[] samples){for(float s:samples){ring[(int)(end%ring.length)]=s;end++;}}
 void completed(long frame){completed(frame,false);}
 // carry: the next utterance begins exactly at the cut, inside running speech.
 void completed(long frame,boolean carry){carried=carry;closed=Math.max(closed,frame);onset=-1;utterance++;lengthLimited=exceptionUsed=false;blockedId=-1;}
 Snapshot observe(boolean speech){return observe(speech,false,false,false);}
 // paused: a short silence while the main VAD still holds the utterance open; pauseStarted: its first window.
 // pauseCaption: experimental extra inference at the start of every pause.
 Snapshot observe(boolean speech,boolean paused,boolean pauseStarted,boolean pauseCaption){
  speaking=speech;
  if(!speech)return null;
  if(onset<0){onset=end;next=end+first;last=-1;}
  long speechStart=carried?closed:Math.max(closed,onset-DETECTION_LAG);
  if(optimize){
   if(!lengthLimited&&end-speechStart>=maximum){lengthLimited=true;lengthSuppressed++;}
   if(lengthLimited){blockedId=utterance;return null;}
   if(paused&&!pauseCaption){
    if(captionedId>=utterance){if(blockedId!=utterance)pauseSuppressed++;blockedId=utterance;return null;}
    // Nothing shown yet: one attempt per utterance, so short words do not wait for the final.
    if(exceptionUsed||!pauseStarted&&end<next)return null;
    exceptionUsed=true;return snapshot(speechStart,true);
   }
   blockedId=-1;
  }
  if(pauseStarted&&pauseCaption){if(end==last)return null;return snapshot(speechStart,true);}
  if(paused||end<next)return null;
  return snapshot(speechStart,false);
 }
 private Snapshot snapshot(long speechStart,boolean pause){
  int wait=interval;if(optimize&&end-speechStart>=LONG)wait=Math.max(wait,LONG_INTERVAL);next=end+wait;last=end;
  long start=Math.max(Math.max(closed,end-ring.length),carried?closed:Math.max(0,onset-PREROLL));
  float[] a=new float[(int)(end-start)];for(int i=0;i<a.length;i++)a[i]=ring[(int)((start+i)%ring.length)];
  return new Snapshot(utterance,start,end,a,speechStart,pause);
 }
 static final class Snapshot {final long id,start,end,speechStart;final float[] audio;final boolean pause;Snapshot(long id,long s,long e,float[] a,long speechStart,boolean pause){this.id=id;start=s;end=e;audio=a;this.speechStart=speechStart;this.pause=pause;}}
}
