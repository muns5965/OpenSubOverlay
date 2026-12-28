package dev.muns.opensuboverlay;
// Capture-thread owned; sample coordinates are absolute, not wall-clock time.
// The decoder only reads the volatile fields through blocked()/adapt()/captioned().
final class LiveAudioBuffer {
 static final int RATE=16000,PREROLL=RATE/2,LONG=RATE*6,LONG_INTERVAL=RATE*8/10;
 // RETRY: new audio required after an empty first result. GAP: caption age before the extra one past the length limit.
 // LATE: earliest point past the limit. Many utterances end shortly after it, so a slow device (SLOW, ms) gets no
 // extra caption: it would only delay the final one.
 // FORCED: the capture loop cuts running speech this long after the limit.
 static final int RETRY=RATE/4,GAP=RATE,LATE=RATE*3/10,FORCED=RATE*2,SLOW=450;
 // Samples between the start reported by Silero in sherpa-onnx and its detection.
 static final int DETECTION_LAG=2*512+RATE*12/100;
 private final float[] ring=new float[RATE*14];private final int first,minimum,maximum;private final boolean optimize;
 private long end,onset=-1,closed,next,last=-1,utterance=1;
 // Two independent causes: a pause ends when speech resumes, the length limit only with the next utterance.
 private boolean lengthLimited,exceptionUsed,carried,retryUsed,extensionUsed;
 private volatile int interval;private volatile long captionedId,blockedId=-1;
 private volatile long retryId=-1,retryFrom,inferenceMs;private volatile boolean extensionStopped;private volatile int retried,extended;
 private volatile int floorShort,floorLong;private volatile boolean hot;private boolean extension;private String skip="";private final java.util.TreeMap<String,Integer> skips=new java.util.TreeMap<>();
 private volatile boolean speaking;private volatile int pauseSuppressed,lengthSuppressed;
 LiveAudioBuffer(){this(800,500);}
 LiveAudioBuffer(int firstMs,int intervalMs){this(firstMs,intervalMs,false,10);}
 LiveAudioBuffer(int firstMs,int intervalMs,boolean optimize,int maxSpeechSeconds){first=RATE/1000*firstMs;minimum=RATE/1000*intervalMs;interval=minimum;this.optimize=optimize;maximum=RATE*maxSpeechSeconds;}
 // Off by default: on a phone it rarely ran and could delay the final caption.
 LiveAudioBuffer extension(boolean on){extension=on;return this;}
 // Capture thread. Lower bounds from ThermalPolicy, 0 = none; hot stops the extra caption.
 void thermal(int shortMs,int longMs,boolean hot){floorShort=RATE/1000*shortMs;floorLong=RATE/1000*longMs;this.hot=hot;}
 // Why utterances past the limit got no extra caption. Read after the capture thread has ended.
 java.util.Map<String,Integer> extensionSkips(){return skips;}
 long currentId(){return utterance;}
 boolean speaking(){return speaking;}
 int pauseSuppressed(){return pauseSuppressed;}
 int lengthSuppressed(){return lengthSuppressed;}
 int retried(){return retried;}
 int extended(){return extended;}
 boolean carried(){return carried;}
 // Decoder: nothing could be shown for this snapshot. One early retry per utterance, with at least RETRY new samples.
 void empty(Snapshot s){if(optimize&&!s.trigger.equals("retry")&&retryId<s.id){retryFrom=s.end;retryId=s.id;}}
 void adapt(long inferenceMs){this.inferenceMs=inferenceMs;interval=(int)Math.max(minimum,Math.min(RATE*2,inferenceMs*RATE*2/1000));}
 // Only for text with letters or digits: empty or punctuation-only results are not a caption.
 void captioned(long id){captionedId=Math.max(captionedId,id);}
 // Waiting requests of this utterance are obsolete; checked again right before inference.
 boolean blocked(long id){return optimize&&blockedId==id;}
 boolean blocked(Snapshot s){return blocked(s.id)&&(!s.trigger.equals("extension")||extensionStopped);}
 void append(float[] samples){for(float s:samples){ring[(int)(end%ring.length)]=s;end++;}}
 void completed(long frame){completed(frame,false);}
 // carry: the next utterance begins exactly at the cut, inside running speech.
 void completed(long frame,boolean carry){if(extension&&lengthLimited&&!extensionUsed)skips.merge(skip,1,Integer::sum);carried=carry;closed=Math.max(closed,frame);onset=-1;utterance++;lengthLimited=exceptionUsed=retryUsed=extensionUsed=false;blockedId=-1;}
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
   if(lengthLimited){
    blockedId=utterance;long left=(speechStart+maximum+FORCED-end)*1000/RATE;extensionStopped=paused||left<inferenceMs;
    // One more caption between the limit and the forced cut, only if it surely ends before the cut.
    if(!extension||extensionUsed)return null;
    skip=hot?"thermal":inferenceMs>SLOW?"slow_inference":paused?"pause":end-speechStart<maximum+LATE?"ended_early":last>=0&&end-last<GAP?"recent_caption":left*2<inferenceMs*3?"no_time":"";
    if(!skip.isEmpty())return null;
    extensionUsed=true;extended++;return snapshot(speechStart,"extension");
   }
   if(paused&&!pauseCaption){
    if(captionedId>=utterance){if(blockedId!=utterance)pauseSuppressed++;blockedId=utterance;return null;}
    // Nothing shown yet: one attempt per utterance, so short words do not wait for the final.
    if(exceptionUsed||!pauseStarted&&end<next)return null;
    exceptionUsed=true;return snapshot(speechStart,"pause");
   }
   blockedId=-1;
  }
  if(pauseStarted&&pauseCaption){if(end==last)return null;return snapshot(speechStart,"pause");}
  if(paused)return null;
  boolean retry=optimize&&!retryUsed&&retryId==utterance&&captionedId<utterance&&last==retryFrom&&end>=last+RETRY&&end<next;
  if(retry){retryUsed=true;retried++;}
  if(!retry&&end<next)return null;
  if(retryId==utterance)retryUsed=true;
  return snapshot(speechStart,retry?"retry":"interval");
 }
 private Snapshot snapshot(long speechStart,String trigger){
  int wait=interval;if(optimize&&end-speechStart>=LONG)wait=Math.max(wait,LONG_INTERVAL);wait=Math.max(wait,end-speechStart>=LONG?floorLong:floorShort);next=end+wait;last=end;
  long start=Math.max(Math.max(closed,end-ring.length),carried?closed:Math.max(0,onset-PREROLL));
  float[] a=new float[(int)(end-start)];for(int i=0;i<a.length;i++)a[i]=ring[(int)((start+i)%ring.length)];
  return new Snapshot(utterance,start,end,a,speechStart,trigger,carried,wait*1000/RATE);
 }
 static final class Snapshot {final long id,start,end,speechStart;final float[] audio;final boolean pause,carried;final String trigger;final int waitMs;Snapshot(long id,long s,long e,float[] a,long speechStart,String trigger,boolean carried,int waitMs){this.waitMs=waitMs;this.id=id;start=s;end=e;audio=a;this.speechStart=speechStart;this.trigger=trigger;pause=trigger.equals("pause");this.carried=carried;}}
}
