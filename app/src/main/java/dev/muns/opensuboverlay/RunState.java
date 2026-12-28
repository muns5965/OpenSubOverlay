package dev.muns.opensuboverlay;
import java.util.Locale;
// What the user sees about a run. Pure text and numbers so that it can be tested without Android.
final class RunState {
 enum Phase{IDLE,PREPARING,RUNNING,FINISHING,ENDED}
 final Phase phase;final boolean replay;final long doneMs,totalMs,silentMs;final String reason,error,setup;
 RunState(Phase p,boolean replay,long done,long total,long silent,String reason,String error){this(p,replay,done,total,silent,reason,error,"");}
 // setup: language and the engine that really runs, for example 한국어 · SenseVoice.
 RunState(Phase p,boolean replay,long done,long total,long silent,String reason,String error,String setup){this.setup=setup;phase=p;this.replay=replay;doneMs=total>0?Math.min(done,total):done;totalMs=total;silentMs=silent;this.reason=reason;this.error=error;}
 static RunState idle(){return new RunState(Phase.IDLE,false,0,0,0,"","");}
 static String clock(long ms){long s=ms/1000;return s>=3600?String.format(Locale.US,"%d:%02d:%02d",s/3600,s/60%60,s%60):String.format(Locale.US,"%d:%02d",s/60,s%60);}
 int permille(){return totalMs<=0?0:(int)Math.min(1000,doneMs*1000/totalMs);}
 String position(){return replay&&totalMs>0?clock(doneMs)+" / "+clock(totalMs)+" ("+permille()/10+"%)":clock(doneMs)+" 경과";}
 // Replay only: without playback nothing else keeps the screen on.
 boolean keepScreenOn(){return replay&&(phase==Phase.PREPARING||phase==Phase.RUNNING||phase==Phase.FINISHING);}
 boolean failed(){return phase==Phase.ENDED&&!reason.equals("wav_eof")&&!reason.equals("user_or_system_stop")&&!reason.equals("projection_stopped");}
 String title(){switch(phase){
  case IDLE:return "대기 중";
  case PREPARING:return (replay?"WAV 재인식 ":"실시간 인식 ")+position();
  case RUNNING:return (replay?"WAV 재인식 ":"실시간 인식 ")+position();
  case FINISHING:return "마무리 중 "+position();
  default:return reason.equals("wav_eof")?"완료: 끝까지 인식함 ("+clock(totalMs)+")":reason.equals("user_or_system_stop")?"종료함: "+position():reason.equals("projection_stopped")?"화면 캡처가 끝나 종료됨: "+position():"오류로 중단됨: "+position();}}
 String line(){String d=detail();return setup.isEmpty()?d:d.isEmpty()?setup:setup+" · "+d;}
 String detail(){switch(phase){
  case IDLE:return "";
  case PREPARING:return "음성인식 모델 불러오는 중";
  case RUNNING:return silentMs<3000?"음성 인식 중":"대사 없음 ("+silentMs/1000+"초째) · 정상 동작 중";
  case FINISHING:return "남은 음성 처리 중";
  default:return failed()?(error.isEmpty()?reason:error):"";}}
}
