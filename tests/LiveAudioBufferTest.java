package dev.muns.opensuboverlay;
public final class LiveAudioBufferTest {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args){
 LiveAudioBuffer r=new LiveAudioBuffer();r.append(new float[16000]);check(r.observe(false)==null,"silence");check(r.observe(true)==null,"onset");
 r.append(new float[12800]);LiveAudioBuffer.Snapshot a=r.observe(true);check(a!=null&&a.id==1&&a.start==8000&&a.end==28800,"first partial");
 r.append(new float[7999]);check(r.observe(true)==null,"interval");r.append(new float[1]);a=r.observe(true);check(a!=null&&a.id==1&&a.end==36800,"repeat");
 r.adapt(600);r.append(new float[8000]);check(r.observe(true)!=null,"scheduled interval");r.append(new float[8000]);check(r.observe(true)==null,"adaptive interval");
 r.completed(43000);r.observe(true);r.append(new float[12800]);a=r.observe(true);check(a!=null&&a.id==2&&a.start>=43000,"new utterance");
 r.completed(a.end);r.append(new float[240000]);r.observe(true);r.append(new float[12800]);a=r.observe(true);check(a!=null&&a.audio.length==20800,"ring wrap");
 LiveCaptionOrder o=new LiveCaptionOrder();check(o.accept(1,1144320,false),"g9 partial");check(o.accept(1,1141792,true),"g9 trimmed final");check(!o.accept(1,1145000,false),"late partial");check(o.accept(2,1469440,false),"g13 partial");check(o.accept(2,1468448,true),"g13 trimmed final");check(o.accept(3,1500000,false),"next");check(!o.accept(2,1600000,true),"old final");check(!o.accept(3,1499999,false),"old partial");
 LiveAgreement l=new LiveAgreement();check(l.stablePrefix(1,"abc",false)==0,"first");check(l.stablePrefix(1,"abcd",false)==3,"agreement");check(l.stablePrefix(1,"ax",false)==1,"correction");check(l.stablePrefix(1,"final",true)==5,"final wins");check(l.stablePrefix(2,"final",false)==0,"reset");
 System.out.println("LiveAudioBufferTest passed");
 }
}
