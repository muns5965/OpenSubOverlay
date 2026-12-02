package dev.muns.opensuboverlay;
import java.io.*;
import java.nio.file.Files;
public final class DiagnosticTest {
 static void check(boolean b,String name){if(!b)throw new AssertionError(name);}
 static int le(byte[] a,int p){return (a[p]&255)|((a[p+1]&255)<<8)|((a[p+2]&255)<<16)|((a[p+3]&255)<<24);}
 public static void main(String[] args)throws Exception{
  File f=File.createTempFile("capture-test",".wav");
  try{try(DiagnosticWav w=new DiagnosticWav(f)){w.append(new float[]{-1,0,.5f,1},4);w.append(new float[]{.25f,0},1);check(w.frames()==5,"frames");}
  byte[] a=Files.readAllBytes(f.toPath());check(a.length==54&&le(a,4)==46&&le(a,24)==16000&&le(a,40)==10,"WAV header");check((a[44]&255)==0&&(a[45]&255)==128&&(a[50]&255)==255&&(a[51]&255)==127,"PCM clipping");
  }finally{f.delete();}
  check(PartialCaption.text("理解度100%。").equals("理解度100%"),"period");check(PartialCaption.text("本当？").equals("本当？"),"question");
  check(!PartialCaption.refresh(1,"same",false,1,"same",false),"unchanged");check(PartialCaption.refresh(1,"same",false,1,"same",true),"final refresh");
  check(SpeakerMatch.assign(0,100,new int[]{0,40},new int[]{40,100},new int[]{2,-1})==2,"adequate coverage");
  check(SpeakerMatch.assign(0,100,new int[]{0,20},new int[]{20,100},new int[]{2,-1})==-1,"low coverage");
  check(SpeakerMatch.assign(0,100,new int[]{0,40,70},new int[]{40,70,100},new int[]{2,3,-1})==-1,"weak dominance");
  System.out.println("DiagnosticTest passed");
 }
}
