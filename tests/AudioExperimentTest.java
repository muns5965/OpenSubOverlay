package dev.muns.opensuboverlay;
import java.io.*;import java.nio.file.Files;
public final class AudioExperimentTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 static double rms(boolean fir,int hz){AudioDecimator d=new AudioDecimator(48000,fir);double sum=0;int count=0;for(int i=0;i<48000;i++)if(d.push((float)Math.sin(2*Math.PI*hz*i/48000.0))&&i>480){sum+=d.value()*d.value();count++;}return Math.sqrt(sum/count);}
 static int le(byte[] a,int p){return (a[p]&255)|((a[p+1]&255)<<8)|((a[p+2]&255)<<16)|((a[p+3]&255)<<24);}
 public static void main(String[] args)throws Exception{
  AudioDecimator d=new AudioDecimator(48000,false);check(!d.push(1)&&!d.push(2)&&d.push(3)&&d.value()==2,"mean baseline");
  d=new AudioDecimator(16000,true);check(d.push(.25f)&&d.value()==.25f,"16k passthrough");
  d=new AudioDecimator(48000,true);int n=0;for(int i=0;i<48000;i++)if(d.push(1))n++;check(n==16000&&Math.abs(d.value()-1)<1e-6,"count and DC");
  check(rms(true,1000)>.69,"passband");check(rms(true,10000)<.01&&rms(true,10000)<rms(false,10000)/20,"alias rejection");
  check(AudioExperiment.choice(99,AudioExperiment.THRESHOLDS,40)==40,"invalid config");
  File f=File.createTempFile("raw-pcm",".wav");try{try(DiagnosticWav w=new DiagnosticWav(f,48000,2)){w.appendRaw(new short[]{-32768,32767,123,-456,99},5);}
  byte[] a=Files.readAllBytes(f.toPath());check(a.length==52&&le(a,24)==48000&&le(a,28)==192000&&le(a,40)==8&&(a[22]&255)==2,"stereo header/alignment");check((a[44]&255)==0&&(a[45]&255)==128&&(a[46]&255)==255&&(a[47]&255)==127,"raw samples");}finally{f.delete();}
  System.out.println("AudioExperimentTest passed");
 }
}
