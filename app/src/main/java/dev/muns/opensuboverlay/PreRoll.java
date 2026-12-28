package dev.muns.opensuboverlay;
// Capture-thread owned. Prepends audio just before the VAD start. Never reaches into
// audio already handed to the previous segment, so no sample is decoded twice.
final class PreRoll {
 private final float[] ring=new float[16000*20];private final int frames;private long end;
 PreRoll(int ms){frames=ms*16;}
 void append(float[] samples){for(float s:samples){ring[(int)(end%ring.length)]=s;end++;}}
 long start(long vadStart,long previousEnd){return Math.min(vadStart,Math.max(Math.max(0,end-ring.length),Math.max(previousEnd,vadStart-frames)));}
 float[] extend(float[] segment,long vadStart,long from){
  int extra=(int)(vadStart-from);if(extra<=0)return segment;
  float[] out=new float[extra+segment.length];for(int i=0;i<extra;i++)out[i]=ring[(int)((from+i)%ring.length)];
  System.arraycopy(segment,0,out,extra,segment.length);return out;
 }
 // Without token timing a cue covers the whole decoded audio; do not show it during the pre-roll.
 static SubtitleSplitter.Cue trim(SubtitleSplitter.Cue c,long audioStart,long audioEnd,long vadStart){
  return c.speechStart==audioStart&&c.speechEnd==audioEnd&&vadStart>c.start&&vadStart<c.end?new SubtitleSplitter.Cue(vadStart,c.end,vadStart,c.speechEnd,c.text):c;
 }
}
