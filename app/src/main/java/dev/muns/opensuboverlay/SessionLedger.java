package dev.muns.opensuboverlay;
import java.util.*;import java.util.regex.*;
// Tells apart: speech never detected, queue drop, tail not processed at stop, abnormal process death.
final class SessionLedger {
 private long detected,queued,dropped,decoded,empty,skipped,written,lastDetected,lastDecoded,lastWritten;
 synchronized void detected(long end){detected++;lastDetected=end;}
 synchronized void queued(){queued++;}
 synchronized void dropped(){dropped++;}
 synchronized void decoded(long end){decoded++;lastDecoded=end;}
 synchronized void skipped(){skipped++;}
 synchronized void empty(long end){empty++;lastWritten=end;}
 synchronized void written(long end){written++;lastWritten=end;}
 static String sec(long frame){return String.format(Locale.US,"%.2f",frame/16000.0);}
 synchronized String verdict(){return queued>decoded+skipped?"DECODE_INCOMPLETE":decoded>written+empty?"WRITE_INCOMPLETE":dropped>0?"QUEUE_DROP":"OK";}
 synchronized String counters(){return "detected="+detected+" queued="+queued+" dropped="+dropped+" decoded="+decoded+" empty="+empty+" short="+skipped+" written="+written+" lastDetected="+sec(lastDetected)+" lastDecoded="+sec(lastDecoded)+" lastWritten="+sec(lastWritten);}
 synchronized String summary(long frames){return "SESSION_SUMMARY verdict="+verdict()+" captured="+sec(frames)+" afterLastSpeech="+sec(Math.max(0,frames-lastDetected))+" "+counters();}

 private static String last(String log,String event){String r=null;Matcher m=Pattern.compile("(?m)^\\d+ "+event+" (\\d+)").matcher(log);while(m.find())r=m.group(1);return r;}
 private static String value(String line,String key){Matcher m=Pattern.compile(key+"=(\\S+)").matcher(line);return m.find()?m.group(1):"?";}
 // A recorded failure always outranks the counters: zero of zero segments is not success.
 private static String failure(String log){Matcher m=Pattern.compile("(?m)^\\d+ (START|AUDIO_READ|CAPTURE|VAD_FLUSH|ASR|SUBTITLE)_ERROR").matcher(log);if(!m.find())return null;
  switch(m.group(1)){case "START":return "캡처 시작 실패";case "AUDIO_READ":return "오디오 읽기 오류";case "ASR":return "음성인식 엔진 오류";case "SUBTITLE":return "자막 저장 오류";default:return "캡처·음성 검출 오류";}}
 static String diagnose(String log){
  if(log==null||log.isEmpty())return "실행 상태 로그 없음";
  if(!Pattern.compile("(?m)^\\d+ START v").matcher(log).find())return "이전 버전 로그: 단계별 판정 불가"+(log.contains(" SERVICE_DESTROY")?"":" (정상 종료 기록 없음)");
  Matcher m=Pattern.compile("(?m)^\\d+ (SESSION_SUMMARY .*)$").matcher(log);String line=null;while(m.find())line=m.group(1);
  String failed=failure(log);
  if(line!=null){String v=value(line,"verdict"),d;
   if(failed==null&&v.equals("OK")&&value(line,"detected").equals("0"))return "음성이 검출되지 않음 (녹음 "+value(line,"captured")+"초)";
   switch(v){case "OK":d="정상: 검출된 음성 모두 처리";break;case "QUEUE_DROP":d="대기열 초과로 "+value(line,"dropped")+"개 구간 누락";break;case "DECODE_INCOMPLETE":d="종료 시 남은 음성이 인식되지 않음";break;case "WRITE_INCOMPLETE":d="인식 후 자막 저장이 끝나지 않음";break;default:d=v;}
   if(failed!=null)d="오류로 중단됨: "+failed+(v.equals("OK")?"":"\n"+d);
   return d+"\n마지막 음성 검출 "+value(line,"lastDetected")+"초 / 전체 "+value(line,"captured")+"초 (이후 "+value(line,"afterLastSpeech")+"초는 음성 미검출)";}
  if(failed!=null)return "오류로 중단됨: "+failed+"\n종료 요약이 기록되지 않음";
  String s=last(log,"SEGMENT"),d=last(log,"DECODED"),w=last(log,"WRITTEN");String stage;
  if(s==null)stage="음성 구간 검출 전";else if(!s.equals(d)&&(d==null||Long.parseLong(d)<Long.parseLong(s)))stage="음성인식 단계 (구간 "+s+")";else if(d!=null&&!d.equals(w))stage="화자 분리·저장 단계 (구간 "+d+")";else stage="구간 처리 사이 (마지막 구간 "+s+")";
  return (log.contains(" SERVICE_DESTROY")?"종료 처리 중 앱이 중단됨: ":"실행 중 앱이 비정상 종료됨: ")+stage+"\n네이티브 충돌 상세와 앱 종료 원인을 함께 확인하세요";
 }
}
