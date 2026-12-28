package dev.muns.opensuboverlay;
import java.util.*;
public final class V16Test {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static float[] ramp(int from,int n){float[] a=new float[n];for(int i=0;i<n;i++)a[i]=from+i;return a;}
 public static void main(String[] args)throws Exception{
  // Pre-roll: exact samples, no overlap with the previous segment, survives ring wrap.
  PreRoll p=new PreRoll(300);for(int i=0;i<40;i++)p.append(ramp(i*16000,16000));
  long vad=600000,from=p.start(vad,0);check(from==vad-4800,"pre-roll length");float[] x=p.extend(ramp((int)vad,100),vad,from);
  check(x.length==4900,"extended length");for(int i=0;i<x.length;i++)check(x[i]==(float)(from+i),"continuous samples");
  check(p.start(vad,vad-1000)==vad-1000,"no overlap");check(p.start(vad,vad)==vad,"adjacent");check(p.extend(x,vad,vad)==x,"unchanged");
  check(new PreRoll(200).start(100,0)==0,"session start");
  SubtitleSplitter.Cue c=PreRoll.trim(new SubtitleSplitter.Cue(1000,9000,"a"),1000,9000,5800);check(c.start==5800&&c.end==9000,"untimed cue");
  c=PreRoll.trim(new SubtitleSplitter.Cue(2000,9000,3000,8000,"a"),1000,9000,5800);check(c.start==2000,"timed cue kept");
  // Live scheduling.
  LiveAudioBuffer d=new LiveAudioBuffer(),b=new LiveAudioBuffer(400,300);float[] ms100=new float[1600];
  int first=0,firstDefault=0;for(int i=0;i<30;i++){b.append(ms100);d.append(ms100);if(b.observe(true)!=null&&first==0)first=i;if(d.observe(true)!=null&&firstDefault==0)firstDefault=i;}
  check(first==4&&firstDefault==8,"first partial 400/800 ms "+first+"/"+firstDefault);
  b.append(ms100);LiveAudioBuffer.Snapshot s=b.observe(true,true,true,true);check(s!=null&&s.pause,"pause partial");check(b.observe(true,true,true,true)==null,"no duplicate at same frame");
  for(int i=0;i<10;i++){b.append(ms100);check(b.observe(true,true,false,true)==null,"quiet during pause");}
  b.append(ms100);check(b.observe(true,false,false,true)!=null,"resumes after pause");
  b=new LiveAudioBuffer(800,500);b.append(ms100);b.observe(true);b.append(ms100);s=b.observe(true,true,true,true);check(s!=null&&s.speechStart==0,"short word shown before first interval");
  b=new LiveAudioBuffer(400,300);b.adapt(5000);b.append(ms100);b.observe(true);int n=0;for(int i=0;i<40;i++){b.append(ms100);if(b.observe(true)!=null)n++;}check(n==2,"slow device capped at 2 s "+n);
  // Statistics.
  LatencyStats l=new LatencyStats();check(l.p95()==-1&&l.mean()==-1,"empty");for(int i=1;i<=100;i++)l.add(i);check(l.p50()==50&&l.mean()==51&&l.p95()==95&&l.count()==100,"mean/p95");
  // Diarization windows.
  check(SpeakerWindows.starts(160000).equals(List.of(0)),"one window");
  for(int len:new int[]{160001,160576,177984,200000,320000,500000}){List<Integer> w=SpeakerWindows.starts(len);int end=0;for(int st:w){check(st<=end&&st+160000<=len,"window bounds "+len);end=st+160000;}check(end==len&&w.size()>1,"cover "+len);}
  List<int[]> j=SpeakerWindows.join(List.of(new int[]{0,60000,0},new int[]{70000,160000,1}),160000,List.of(new int[]{0,45000,1},new int[]{52000,150000,0},new int[]{152000,160000,2}),17000);
  check(j.size()==3&&j.get(1)[1]==167000&&j.get(1)[2]==1&&j.get(2)[0]==169000&&j.get(2)[2]==2,"speaker ids matched by overlap");
  for(int i=1;i<j.size();i++)check(j.get(i)[0]>=j.get(i-1)[1],"ordered");
  String[] tk={"出","て","た","サ","イ","コ","パ","ス","だ","マ","ジ","か","よ"};float[] tm=new float[13];int[] sp=new int[13];for(int i=0;i<13;i++){tm[i]=i*.4f;sp[i]=i<4?0:1;}
  List<SubtitleSplitter.Cue> cues=SubtitleSplitter.split(String.join("",tk),tk,tm,0,96000,true,null,sp);StringBuilder all=new StringBuilder();for(SubtitleSplitter.Cue q:cues){all.append(q.text);check(!q.text.endsWith("サ"),"katakana word kept whole");}check(all.toString().equals(String.join("",tk)),"no text lost");
  // Loss diagnosis.
  SessionLedger g=new SessionLedger();for(int i=1;i<=3;i++){g.detected(i*16000);g.queued();}g.decoded(16000);g.written(16000);check(g.verdict().equals("DECODE_INCOMPLETE"),"tail");
  g.decoded(32000);g.decoded(48000);check(g.verdict().equals("WRITE_INCOMPLETE"),"write");g.empty(32000);g.written(48000);check(g.verdict().equals("OK"),"ok");
  g.detected(64000);g.dropped();check(g.verdict().equals("QUEUE_DROP"),"drop");
  String start="1 START v0.0.16\n";
  check(SessionLedger.diagnose(start+"2 "+g.summary(320000)+"\n").contains("1개 구간 누락"),"drop text");
  check(SessionLedger.diagnose(start+"2 SEGMENT 7 1-2\n3 DECODED 7\n").contains("비정상 종료됨: 화자 분리"),"crash after ASR");
  check(SessionLedger.diagnose(start+"2 SEGMENT 7 1-2\n3 DECODED 7\n4 WRITTEN 7\n5 SEGMENT 8 2-3\n6 SERVICE_DESTROY x\n").contains("종료 처리 중 앱이 중단됨: 음성인식"),"crash in ASR");
  check(SessionLedger.diagnose("1 START\n").startsWith("이전 버전"),"old log");
  SessionLedger none=new SessionLedger();
  check(SessionLedger.diagnose(start+"2 START_ERROR\n3 "+none.summary(0)+"\n").startsWith("오류로 중단됨: 캡처 시작"),"start failure is not success");
  check(SessionLedger.diagnose(start+"2 ASR_ERROR\n3 "+none.summary(16000)+"\n").contains("음성인식 엔진"),"ASR failure is not success");
  check(SessionLedger.diagnose(start+"3 "+none.summary(16000)+"\n").startsWith("음성이 검출되지 않음"),"nothing detected");
  java.io.File log=java.io.File.createTempFile("status",".txt");try{StringBuilder text=new StringBuilder(start);for(int i=0;i<2000;i++)text.append(i).append(" HEARTBEAT frames=1 padding padding padding\n");text.append("9 ").append(g.summary(320000)).append('\n');java.nio.file.Files.writeString(log.toPath(),text);
   check(log.length()>24000&&SessionLedger.diagnose(SessionRecovery.events(log)).contains("1개 구간 누락"),"long log keeps version and summary");}finally{log.delete();}
  // v0.0.15 replay failed because "%" was parsed as a format specifier.
  check(WavInput.progress(true,1,5,50,200).equals("WAV 고속 1/5 | 25.0%\n"),"progress");
  System.out.println("V16Test passed");
 }
}
