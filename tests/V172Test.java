package dev.muns.opensuboverlay;
public final class V172Test {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static final float[] W=new float[512];
 static LiveAudioBuffer.Snapshot run(LiveAudioBuffer b,int windows,boolean paused){LiveAudioBuffer.Snapshot last=null;for(int i=0;i<windows;i++){b.append(W);LiveAudioBuffer.Snapshot s=b.observe(true,paused,false,false);if(s!=null)last=s;}return last;}
 static LiveAudioBuffer.Snapshot next(LiveAudioBuffer b){LiveAudioBuffer.Snapshot s=null;for(int i=0;i<200&&s==null;i++){b.append(W);s=b.observe(true,false,false,false);}return s;}
 public static void main(String[] a){
  // Retry: once, with 250 ms of new audio, then the normal interval.
  LiveAudioBuffer b=new LiveAudioBuffer(400,500,true,10);LiveAudioBuffer.Snapshot s=next(b);b.empty(s);LiveAudioBuffer.Snapshot r=next(b);
  check(r.trigger.equals("retry")&&r.end-s.end>=4000&&r.end-s.end<4512,"retry after "+(r.end-s.end));b.empty(r);LiveAudioBuffer.Snapshot n=next(b);check(n.trigger.equals("interval")&&n.end-r.end>=8000&&b.retried()==1,"one retry only");
  b.empty(n);check(next(b).trigger.equals("interval")&&b.retried()==1,"no second retry");
  b=new LiveAudioBuffer(400,500,true,10);s=next(b);b.empty(s);b.captioned(s.id);check(next(b).trigger.equals("interval"),"no retry once shown");
  b=new LiveAudioBuffer(400,500,true,10);s=next(b);b.empty(s);check(run(b,8,true)==null||b.retried()==0,"not in a pause");
  b=new LiveAudioBuffer(400,500,true,10);s=next(b);b.empty(s);b.completed(s.end);check(next(b).trigger.equals("interval")&&b.retried()==0,"not after the final");
  // A late empty result must not add a second request next to the normal one.
  b=new LiveAudioBuffer(400,500,true,10);s=next(b);n=next(b);b.empty(s);r=next(b);check(b.retried()==0&&r.end-n.end>=8000,"late result");
  b=new LiveAudioBuffer(400,500,false,10);s=next(b);b.empty(s);check(next(b).trigger.equals("interval"),"off without optimization");
  // Extension past the limit, for every setting.
  for(int max:new int[]{4,6,8,10}){b=new LiveAudioBuffer(400,500,true,max).extension(true);b.adapt(200);int ext=0;long before=-1;for(int i=0;i*512<16000*(max+2);i++){b.append(W);s=b.observe(true,false,false,false);if(s==null)continue;if(s.trigger.equals("extension")){ext++;check(s.end-before>=16000&&s.end-s.speechStart>=16000L*max,"gap");check(!b.blocked(s)&&b.blocked(s.id),"allowed");
    long left=s.speechStart+16000L*(max+2)-s.end;check(left*1000/16000>=300,"ends before the cut");}else{check(s.end-s.speechStart<16000L*max,"normal ones stop at the limit");before=s.end;}}check(ext==1&&b.extended()==1&&b.lengthSuppressed()==1,"one extension at "+max+": "+ext);}
  b=new LiveAudioBuffer(400,500,true,10).extension(true);b.adapt(451);check(run(b,16000*12/512,false).trigger.equals("interval")&&b.extended()==0,"too slow: no extension");
  b=new LiveAudioBuffer(400,500,true,10).extension(true);b.adapt(200);run(b,16000*10/512+2,false);s=null;for(int i=0;i<40&&(s==null||!s.trigger.equals("extension"));i++){b.append(W);s=b.observe(true,false,false,false);}
  check(s!=null&&!b.blocked(s),"waiting");b.append(W);b.observe(true,true,true,false);check(b.blocked(s),"dropped at a pause");
  // Screen timing.
  CaptionTiming t=new CaptionTiming();t.shown(1,1,"あ",false,1000,1400,0,false,false);t.drawn(1,1600);t.shown(2,1,"あい",false,1000,1900,0,false,false);t.drawn(2,2100);t.shown(3,1,"あい",true,1000,3000,3350,false,false);t.drawn(3,3500);
  check(t.first.mean()==600&&t.end.mean()==500&&t.decided.mean()==150&&t.gap.mean()==500&&t.gap.count()==1,"basic");
  t.shown(4,2,"か",true,4000,5000,7000,false,true);t.drawn(4,7200);check(t.readable.mean()==5100&&t.end.count()==1&&t.decided.p95()==200,"quiet cut kept apart");
  t.shown(5,3,"き",false,5000,7000,0,true,false);t.drawn(5,7500);check(t.first.count()==2,"carried start kept apart");t.hidden(9000);check(t.readable.count()==3&&t.undrawn()==0,"hidden");
  t.shown(6,4,"く",false,1,1,0,false,false);t.shown(7,4,"くけ",false,1,1,0,false,false);check(t.undrawn()==1,"undrawn");
  check(CaptionTiming.keep(184)==516&&CaptionTiming.keep(700)==0&&CaptionTiming.keep(5000)==0,"minimum time");
  // Screen stays on for replay only.
  for(RunState.Phase p:RunState.Phase.values()){boolean on=p!=RunState.Phase.IDLE&&p!=RunState.Phase.ENDED;check(new RunState(p,true,1,2,0,"","").keepScreenOn()==on&&!new RunState(p,false,1,0,0,"","").keepScreenOn(),"screen "+p);}
  System.out.println("V172Test passed");
 }
}
