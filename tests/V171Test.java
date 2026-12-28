package dev.muns.opensuboverlay;
import java.io.*;import java.nio.file.*;import java.util.*;
public final class V171Test {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static float[] tone(int n){float[] a=new float[n];for(int i=0;i<n;i++)a[i]=(float)Math.sin(i*.3)*.4f;return a;}
 static QuietSplit.Piece piece(float[] x,int s,int e,String c){return new QuietSplit.Piece(Arrays.copyOfRange(x,s,e),s,s,e,c);}
 public static void main(String[] args)throws Exception{
  // 11 s of speech with one quiet gap at 9.0-9.2 s.
  float[] x=tone(16000*20);for(int i=144000;i<147200;i++)x[i]*=.01f;
  PreRoll ring=new PreRoll(300);ring.append(x);QuietSplit q=new QuietSplit();
  List<QuietSplit.Piece> r=q.add(piece(x,0,176000,"flush"),true,ring);
  check(r.size()==1&&r.get(0).end>144000&&r.get(0).end<147200&&r.get(0).cut.equals("quiet")&&q.pending(),"cut in the gap");long c=r.get(0).end;
  r=q.add(piece(x,177000,240000,"silence"),false,ring);
  check(r.size()==1&&r.get(0).start==c&&r.get(0).end==240000&&r.get(0).audio.length==240000-c&&!q.pending(),"rest joined");
  check(Arrays.equals(r.get(0).audio,Arrays.copyOfRange(x,(int)c,240000)),"no sample lost or doubled");
  q.add(piece(x,0,176000,"flush"),true,ring);check(q.expire(176000+8000)==null,"waits");QuietSplit.Piece t=q.expire(176000+8001);check(t.start==c&&t.end==176000&&t.cut.equals("tail")&&!q.pending(),"rest alone after a pause");
  q.add(piece(x,0,176000,"flush"),true,ring);r=q.add(piece(x,200000,210000,"silence"),false,ring);check(r.size()==2&&r.get(0).end==176000&&r.get(1).start==200000,"distant speech is not joined");
  check(q.finish()==null,"nothing left");r=q.add(piece(x,0,60000,"flush"),true,ring);check(r.size()==1&&r.get(0).end==60000&&!q.pending(),"short audio unchanged");
  r=q.add(piece(x,0,176000,"vad_max"),false,ring);check(r.size()==1&&r.get(0).end==176000,"option off or natural end");
  // Provisional captions after a cut start exactly at the cut.
  LiveAudioBuffer b=new LiveAudioBuffer(400,500,true,10);float[] w=new float[1600];LiveAudioBuffer.Snapshot s=null;for(int i=0;i<110;i++){b.append(w);b.observe(true);}
  b.completed(150000,true);while(s==null){b.append(w);s=b.observe(true);}check(s.id==2&&s.start==150000&&s.speechStart==150000,"carried start "+s.start);
  b.completed(176000);s=null;while(s==null){b.append(w);s=b.observe(true);}check(s.start>=176000,"normal start again");
  // Kanji compounds.
  String text="迅速な身のこなし鍛冶職人の訓度発動しました";String[] tok=text.split("");float[] at=new float[tok.length];for(int i=0;i<at.length;i++)at[i]=i*.45f;int[] sp=new int[tok.length];int job=text.indexOf("職")+1;for(int i=0;i<sp.length;i++)sp[i]=i<job?1:2;
  for(SubtitleSplitter.Cue cue:SubtitleSplitter.split(text,tok,at,0,16000*10,true,null,sp))check(!cue.text.endsWith("職")&&!cue.text.endsWith("鍛冶"),"compound "+cue.text);
  check(SubtitleSplitter.insideHan("職人",1)&&SubtitleSplitter.insideHan("人々",1)&&!SubtitleSplitter.insideHan("人の",1),"han");
  text="モンスターをこんなあっさり武器強化のおかげだ";tok=text.split("");at=new float[tok.length];sp=new int[tok.length];for(int i=0;i<at.length;i++){at[i]=i*.4f;sp[i]=i<text.indexOf("っさり")?1:2;}
  for(SubtitleSplitter.Cue cue:SubtitleSplitter.split(text,tok,at,0,16000*10,true,null,sp))check(!SubtitleSplitter.cannotStart(cue.text.charAt(0)),"small kana start "+cue.text);
  // Run state.
  RunState a=new RunState(RunState.Phase.RUNNING,true,128000,246624,13000,"","");check(a.title().equals("WAV 재인식 2:08 / 4:06 (51%)")&&a.detail().contains("13초째"),a.title());
  check(new RunState(RunState.Phase.RUNNING,false,3725000,0,0,"","").title().equals("실시간 인식 1:02:05 경과"),"live");
  a=new RunState(RunState.Phase.ENDED,true,246700,246624,0,"wav_eof","");check(!a.failed()&&a.title().startsWith("완료")&&a.permille()==1000,"done");
  check(!new RunState(RunState.Phase.ENDED,true,1,2,0,"user_or_system_stop","").failed(),"user stop");a=new RunState(RunState.Phase.ENDED,true,1000,2000,0,"asr_error","X");check(a.failed()&&a.title().startsWith("오류")&&a.detail().equals("X"),"error");
  // Same size, different content must not count as installed.
  File f=File.createTempFile("model","x");Files.write(f.toPath(),new byte[]{1,2,3});String sha=ModelDownload.sha256(f,3,(p,d,n)->{},()->false);check(ModelDownload.valid(f,3,sha,(p,d,n)->{},()->false),"valid");Files.write(f.toPath(),new byte[]{1,2,4});check(!ModelDownload.valid(f,3,sha,(p,d,n)->{},()->false),"same size, damaged");
  check(ExperimentSettings.recommended().get("quietSplit").equals(true)&&ExperimentSettings.compatible().get("quietSplit").equals(false),"presets");
  System.out.println("V171Test passed");
 }
}
