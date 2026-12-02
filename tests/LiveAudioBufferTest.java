package dev.muns.opensuboverlay;
public final class LiveAudioBufferTest {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args){
 LiveAudioBuffer r=new LiveAudioBuffer();r.append(new float[16000]);check(r.observe(false)==null,"silence");check(r.observe(true)==null,"onset");
 r.append(new float[24000]);LiveAudioBuffer.Snapshot a=r.observe(true);check(a!=null&&a.start==8000&&a.end==40000&&a.audio.length==32000,"first partial");check(r.observe(true)==null,"one per speech");
 r.completed(40000);r.observe(true);r.append(new float[24000]);a=r.observe(true);check(a!=null&&a.start==40000,"no previous segment");
 r.completed(64000);r.append(new float[240000]);r.observe(true);r.append(new float[24000]);a=r.observe(true);check(a!=null&&a.audio.length==32000,"ring wrap");
 LiveCaptionOrder o=new LiveCaptionOrder();check(o.accept(100,false),"partial");check(o.accept(120,true),"final");check(!o.accept(100,false),"stale partial");check(o.accept(200,false),"next partial");check(!o.accept(150,true),"stale final");check(o.accept(220,true),"next final");
 System.out.println("LiveAudioBufferTest passed");
 }
}
