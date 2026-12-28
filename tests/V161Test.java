package dev.muns.opensuboverlay;
import java.util.*;
public final class V161Test {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static final float[] W=new float[1600]; // 100 ms
 static LiveAudioBuffer.Snapshot step(LiveAudioBuffer b,boolean paused,boolean started){b.append(W);return b.observe(true,paused,started,false);}
 public static void main(String[] args){
  // Intervals: 500 ms, then 800 ms after 6 s, then one last caption before the forced cut (v0.0.17.2).
  LiveAudioBuffer b=new LiveAudioBuffer(400,500,true,10);List<Integer> at=new ArrayList<>();
  for(int i=0;i<130;i++){LiveAudioBuffer.Snapshot s=step(b,false,false);if(s!=null){at.add(i*100);b.captioned(s.id);}}
  int extra=at.remove(at.size()-1);check(b.extended()==1&&extra>=10500&&extra<11500,"one late caption "+extra);
  check(at.get(0)==400&&at.get(1)==900,"early "+at);int early=0,late=0;for(int i=1;i<at.size();i++){int gap=at.get(i)-at.get(i-1);if(at.get(i-1)<5800){check(gap==500,"500 ms "+at);early++;}else{check(gap==800,"800 ms "+at);late++;}}
  check(early>8&&late>3&&at.get(at.size()-1)<10000,"stops at limit "+at);check(b.lengthSuppressed()==1&&b.blocked(1),"limit state");
  // Resumed speech lifts the pause cause only.
  check(step(b,true,true)==null&&step(b,false,false)==null&&b.blocked(1),"limit survives a pause");
  b.completed(200000);check(!b.blocked(2),"new utterance clears limit");
  int n=0;for(int i=0;i<10;i++)if(step(b,false,false)!=null)n++;check(n==2,"next utterance runs "+n);
  // Limit follows the configured maximum.
  b=new LiveAudioBuffer(400,500,true,4);int last=0;for(int i=0;i<80;i++){LiveAudioBuffer.Snapshot x=step(b,false,false);if(x!=null&&!x.trigger.equals("extension"))last=i*100;}check(last>3000&&last<4000,"4 s limit "+last);
  // Pause after a caption: suppressed, waiting request obsolete, resumes at once.
  b=new LiveAudioBuffer(400,500,true,10);LiveAudioBuffer.Snapshot s=null;for(int i=0;i<=4;i++)s=step(b,false,false);check(s!=null,"first");b.captioned(1);
  check(step(b,true,true)==null&&b.blocked(1)&&b.pauseSuppressed()==1,"pause blocks");for(int i=0;i<9;i++)check(step(b,true,false)==null,"quiet");
  check(b.pauseSuppressed()==1,"one episode");check(step(b,false,false)!=null&&!b.blocked(1),"resume");
  // No caption yet: exactly one attempt per utterance, even if results stay empty.
  b=new LiveAudioBuffer(400,500,true,10);step(b,false,false);s=step(b,true,true);check(s!=null&&s.pause&&!b.blocked(1),"exception");
  for(int i=0;i<9;i++)check(step(b,true,false)==null,"only once");step(b,false,false);check(step(b,true,true)==null,"not again in same utterance");
  b.completed(10000);step(b,false,false);check(step(b,true,true)!=null,"reset for next utterance");
  // Compatible mode ignores every new rule.
  b=new LiveAudioBuffer(800,500);n=0;for(int i=0;i<130;i++){b.append(W);if(b.observe(true)!=null)n++;b.captioned(1);}check(n==25&&!b.blocked(1)&&b.lengthSuppressed()==0,"compatible "+n);
  // Settings upgrade.
  Map<String,Object> old=new HashMap<>();old.put("prerollMs",0);old.put("firstMs",800);old.put("fir",true);old.put("vadThreshold",55);
  Map<String,Object> up=ExperimentSettings.upgrade(old);check(up.get("prerollMs").equals(300)&&up.get("firstMs").equals(400)&&!up.containsKey("vadThreshold")&&!up.containsKey("fir"),"upgrade");
  old.putAll(up);check(ExperimentSettings.upgrade(old).isEmpty(),"only once");Map<String,Object> back=ExperimentSettings.backup(old);
  check(back.get("prerollMs").equals(0)&&back.get("firstMs").equals(800)&&back.get("fir").equals(true)&&back.get("vadThreshold").equals(55)&&back.get("optimizePartial").equals(false),"backup");
  Map<String,Object> chosen=new HashMap<>();chosen.put("prerollMs",200);chosen.put("firstMs",600);up=ExperimentSettings.upgrade(chosen);check(!up.containsKey("prerollMs")&&!up.containsKey("firstMs"),"chosen values kept");
  Map<String,Object> v15=new HashMap<>();v15.put("language",0);up=ExperimentSettings.upgrade(v15);check(up.get("prerollMs").equals(300)&&up.get(ExperimentSettings.BACKUP+"firstMs").equals(800),"v0.0.15 without keys");
  up=ExperimentSettings.upgrade(new HashMap<>());check(up.size()==1,"new install");
  check(!ExperimentSettings.recommended().containsKey("fir")&&!ExperimentSettings.compatible().containsKey("fir"),"presets keep FIR");
  System.out.println("V161Test passed");
 }
}
