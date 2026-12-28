package dev.muns.opensuboverlay;
import java.util.*;
public final class V174Test {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static final float[] W=new float[512];
 static LiveAudioBuffer.Snapshot next(LiveAudioBuffer b,boolean paused){for(int i=0;i<400;i++){b.append(W);LiveAudioBuffer.Snapshot s=b.observe(true,paused,false,false);if(s!=null)return s;}return null;}
 // Gap between requests in ms, early in an utterance and past 6 s.
 static int[] gaps(LiveAudioBuffer b){long last=-1;int a=0,z=0;for(int i=0;i<31*10;i++){b.append(W);LiveAudioBuffer.Snapshot s=b.observe(true,false,false,false);if(s==null)continue;b.captioned(1);if(last>=0){int g=(int)(s.end-last)/16;if(s.end<16000*5)a=Math.max(a,g);if(last>16000*13/2)z=Math.max(z,g);}last=s.end;}return new int[]{a,z};}
 static void near(int x,int want,String s){check(x>=want&&x<want+33,s+" "+x+" for "+want);}
 static List<String> cues(String text,String[] t,double[] at,int end,float[] pcm){float[] f=new float[at.length];for(int i=0;i<f.length;i++)f[i]=(float)at[i];List<String> o=new ArrayList<>();for(SubtitleSplitter.Cue c:SubtitleSplitter.split(text,t,f,0,end,true,pcm))o.add(c.text);return o;}
 public static void main(String[] a){
  // Thermal steps with a chosen interval of 300 and 500 ms; twice the inference time still counts.
  int[][] want={{0,300,500,800,800},{1,600,600,1000,1000},{2,800,800,1200,1200},{3,1200,1200,1500,1500},{6,1200,1200,1500,1500}};
  for(int[] w:want)for(int k=0;k<2;k++){ThermalPolicy p=new ThermalPolicy();p.update(w[0],0);LiveAudioBuffer b=new LiveAudioBuffer(400,k==0?300:500,true,10);b.thermal(p.shortMs(),p.longMs(),p.level()>=2);int[] g=gaps(b);near(g[0],w[1+k],"thermal "+w[0]+" short");near(g[1],w[3+k],"thermal "+w[0]+" long");}
  LiveAudioBuffer slow=new LiveAudioBuffer(400,500,true,10);slow.thermal(600,1000,false);slow.adapt(700);near(gaps(slow)[0],1400,"twice the inference time");
  // First caption and early retry do not wait for the thermal limit.
  LiveAudioBuffer b=new LiveAudioBuffer(400,500,true,10);b.thermal(1200,1500,true);LiveAudioBuffer.Snapshot s=next(b,false);check(s.end<=6400+1024&&s.waitMs==1200,"first "+s.end);b.empty(s);LiveAudioBuffer.Snapshot r=next(b,false);check(r.trigger.equals("retry")&&r.end-s.end<4512,"retry when hot");
  // Rise at once, fall only after 60 s without going back up.
  ThermalPolicy p=new ThermalPolicy();check(!p.update(-1,0)&&!p.update(0,0)&&p.level()==0,"start");check(p.update(2,1000)&&p.level()==2,"rise at once");
  check(!p.update(1,10000)&&!p.update(1,50000)&&p.level()==2,"waiting");check(!p.update(2,50000),"back up cancels");check(!p.update(1,52000)&&!p.update(1,100000)&&!p.update(1,111999)&&p.level()==2,"counted from the start again");check(p.update(1,112000)&&p.level()==1,"down after 60 s");
  check(p.update(3,113000)&&p.level()==3&&p.shortMs()==1200,"3 at once");check(!p.update(0,120000)&&!p.update(2,150000)&&!p.update(0,170000)&&p.update(0,180000)&&p.level()==2,"warmest reading of the wait");check(!p.update(0,239999)&&p.update(0,240000)&&p.level()==0,"next step after another 60 s");
  check(!p.update(5,1)==false&&p.level()==3,"capped");
  // Extra caption: off by default, tied to the configured maximum, with reasons when it does not run.
  for(int max:new int[]{4,6,8,10}){b=new LiveAudioBuffer(400,500,true,max).extension(true);b.adapt(200);LiveAudioBuffer c=new LiveAudioBuffer(400,500,true,max);long at=-1;for(int i=0;i*512<16000*(max+2);i++){b.append(W);c.append(W);LiveAudioBuffer.Snapshot x=b.observe(true,false,false,false),y=c.observe(true,false,false,false);if(x!=null&&x.trigger.equals("extension"))at=x.end-x.speechStart;check(y==null||!y.trigger.equals("extension"),"off");}check(at>=16000*max+4800,"after "+max+".3 s: "+at);check(b.extensionSkips().isEmpty()&&c.extensionSkips().isEmpty(),"no reasons");c.completed(16000*(max+2));check(c.extensionSkips().isEmpty(),"none while off");}
  for(String why:new String[]{"thermal","slow_inference","ended_early","pause"}){b=new LiveAudioBuffer(400,500,true,10).extension(true);b.adapt(why.equals("slow_inference")?451:200);if(why.equals("thermal"))b.thermal(800,1200,true);int n=16000*10/512+(why.equals("ended_early")?3:30);for(int i=0;i<n;i++){b.append(W);b.observe(true,why.equals("pause")&&i>=16000*10/512-20,false,false);}b.completed(n*512);check(b.extensionSkips().equals(Map.of(why,1)),why+" "+b.extensionSkips());}
  CaptionTiming t=new CaptionTiming();t.shown(1,1,"a",false,0,0,0,false,false,"interval");t.drawn(1,5);t.shown(2,1,"a",false,0,0,0,false,false,"extension");t.drawn(2,9);check(t.sameExtensions()==1&&!t.pending(),"same text");
  // <unk>: never shown, alone it is no caption, a real question mark stays.
  check(CaptionFilter.visible("断罪した<unk>光を").equals("断罪した光を")&&CaptionFilter.visible("<unk>").isEmpty()&&CaptionFilter.visible("a <unk> b").equals("a b")&&CaptionFilter.visible("はあ?").equals("はあ?"),"visible");
  check(!CaptionFilter.hasText("<unk>")&&!CaptionFilter.hasText("<unk>。")&&CaptionFilter.hasText("<unk>光"),"text");check(CaptionFilter.apply("<unk>うん",1).isEmpty()&&CaptionFilter.apply("必ず<unk>わせる",1).equals("必ず<unk>わせる"),"filter");
  // Splitting still works with <unk> in text and tokens (utterances 46 and 48 of the 10-minute recording).
  List<String> u=cues("ギルドメンバーたちに野タ教のマラクサスを断罪した<unk>光をたたえますギルドメンバーたちに感謝を",new String[]{" ","ギ","ル","ド","メ","ン","バー","たち","に","野","タ","教","の","マ","ラ","ク","サ","ス","を","断","罪","した","<unk>","光","を","た","た","え","ます","ギ","ル","ド","メ","ン","バー","たち","に","感","謝","を"},new double[]{0,.64,.8,.88,1.12,1.2,1.36,1.52,1.76,2.08,2.24,2.48,2.72,2.96,3.12,3.28,3.44,3.6,3.76,3.84,4.08,4.32,4.48,4.72,4.96,5.12,5.28,5.44,5.6,6.4,6.5,6.6,6.7,6.8,6.9,7.1,7.3,7.6,7.8,8},16000*9,null);check(u.size()>1&&String.join("",u).contains("<unk>"),"split with <unk> "+u);
  String[] tk={" ","あなた","に","男","爵","の","爵","位","と","と","も","に","梅","蘭","の","血","を","授","け","ましょう","は","っ","授","か","り","し","血","を","ス","テ","イ","ム","家","の","名","に","お","いて","正","しく","治","め","ること","を","誓","います","。"};double[] tm={0,.16,.48,.64,.88,1.2,1.28,1.52,1.76,1.92,2.08,2.16,2.48,2.72,3.04,3.12,3.36,3.52,3.84,4.08,4.72,5.04,5.68,6,6.16,6.32,6.56,6.72,7.2,7.36,7.52,7.6,7.76,8,8.08,8.24,8.4,8.64,8.88,9.12,9.36,9.68,9.92,10.08,10.24,10.64,10.96};
  u=cues(String.join("",tk).trim(),tk,tm,176640,null);check(u.size()>1&&String.join("|",u).contains("正しく"),"正しく "+u);
  check(SubtitleSplitter.insideWord("正しく",1)&&SubtitleSplitter.insideWord("進まず",1)&&SubtitleSplitter.insideWord("夜だから",1)&&SubtitleSplitter.insideWord("必ず<unk>わせる",7)&&SubtitleSplitter.insideWord("末<unk>",1)&&!SubtitleSplitter.insideWord("獲得かなり",2)&&!SubtitleSplitter.insideWord("強まずは敵",1)&&!SubtitleSplitter.insideWord("はいこの",2),"inside a word");
  // A clear pause may still separate a kanji from the next word.
  String[] pk={"勝","負","だ","この","一","撃","で","決","める","今","まだ","終","わら","ない","ぞ"};double[] pm={0,.3,.6,.9,1.2,1.5,1.8,2.1,2.4,2.8,5.2,5.5,5.8,6.1,6.4};float[] noise=new float[16000*7];Random q=new Random(1);for(int i=0;i<noise.length;i++)noise[i]=i>=16000*3.2&&i<16000*5.1?0:(float)q.nextGaussian()*.05f;
  check(cues(String.join("",pk),pk,pm,16000*7,noise).contains("まだ終わらないぞ"),"pause allows it");check(!cues(String.join("",pk),pk,pm,16000*7,null).contains("まだ終わらないぞ"),"no pause, no cut");
  // Reason for an unsplit utterance.
  List<SubtitleSplitter.Cue> w=SubtitleSplitter.split("違う",new String[]{"別"},new float[]{0},0,16000,true);check(w instanceof SubtitleSplitter.Whole&&((SubtitleSplitter.Whole)w).reason.equals("text"),"reason");
  String[] han=new String[30];float[] hm=new float[30];for(int i=0;i<30;i++){han[i]="漢";hm[i]=i*.5f;}w=SubtitleSplitter.split(String.join("",han),han,hm,0,16000*16,true);check(w.size()==1&&w instanceof SubtitleSplitter.Whole&&((SubtitleSplitter.Whole)w).reason.equals("no_boundary"),"no boundary");
  check(!(SubtitleSplitter.split("はい",new String[]{"はい"},new float[]{0},0,16000,true) instanceof SubtitleSplitter.Whole),"one cue is not a failure");
  check(Arrays.equals(AudioExperiment.THREADS,new int[]{2,3,4,6})&&ExperimentSettings.recommended().get("thermalAdapt").equals(true)&&ExperimentSettings.recommended().get("extendPartial").equals(false)&&ExperimentSettings.compatible().get("thermalAdapt").equals(false),"settings");
  System.out.println("V174Test passed");
 }
}
