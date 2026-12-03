package dev.muns.opensuboverlay;
// Streaming 3:1 decimator. State survives AudioRecord read boundaries.
// Blackman-windowed sinc, 65 taps, 6.8 kHz cutoff; DC gain normalized.
final class AudioDecimator {
 static final int TAPS=65;
 private final int ratio;private final boolean fir;
 private final double[] coeff=new double[TAPS];private final float[] ring=new float[TAPS];
 private int pos,phase;private float sum,value;
 AudioDecimator(int rate,boolean enableFir){
  if(rate!=16000&&rate!=48000)throw new IllegalArgumentException("rate");
  ratio=rate/16000;fir=enableFir&&ratio==3;
  double fc=6800.0/48000,sum=0;
  for(int i=0;i<TAPS;i++){int x=i-(TAPS-1)/2;double sinc=x==0?2*fc:Math.sin(2*Math.PI*fc*x)/(Math.PI*x);double win=.42-.5*Math.cos(2*Math.PI*i/(TAPS-1))+.08*Math.cos(4*Math.PI*i/(TAPS-1));coeff[i]=sinc*win;sum+=coeff[i];}
  for(int i=0;i<TAPS;i++)coeff[i]/=sum;
 }
 boolean push(float x){
  if(ratio==1){value=x;return true;}
  if(fir){ring[pos]=x;if(++pos==TAPS)pos=0;}else sum+=x;
  if(++phase!=ratio)return false;phase=0;
  if(fir){double y=0;int j=pos;for(int i=0;i<TAPS;i++){y+=coeff[i]*ring[j];if(++j==TAPS)j=0;}value=(float)y;}
  else{value=sum/ratio;sum=0;}
  return true;
 }
 float value(){return value;}
 int delayInputFrames(){return fir?32:ratio==3?1:0;}
}
