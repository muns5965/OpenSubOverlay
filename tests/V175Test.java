package dev.muns.opensuboverlay;
import java.io.*;import java.nio.file.*;import java.util.*;
public final class V175Test {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static File file(File d,String n,int size)throws IOException{File f=new File(d,n);Files.write(f.toPath(),new byte[size]);return f;}
 static File base(File d,int id){return new File(d,"capture-"+id+".srt");}
 static String ids(List<WavStore.Entry> l){StringBuilder b=new StringBuilder();for(WavStore.Entry e:l)b.append(SessionRecovery.time(e.base)).append(' ');return b.toString().trim();}
 public static void main(String[] args)throws Exception{
  File d=Files.createTempDirectory("v175").toFile();
  // Model readiness: nvidia, senseVoice, vad.
  int nv=SpeechChoice.PARAKEET,sv=0;
  check(SpeechChoice.missing(nv,true,false,true)==null,"NVIDIA alone");check(SpeechChoice.missing(nv,false,true,true)==null,"fallback");
  check(SpeechChoice.missing(nv,false,false,true).contains("NVIDIA"),"nothing for ja");check(SpeechChoice.missing(sv,true,false,true).contains("SenseVoice"),"other language");
  check(SpeechChoice.missing(nv,true,true,false).contains("음성 감지"),"no VAD");check(SpeechChoice.missing(sv,false,true,true)==null,"SenseVoice alone");
  // VAD migration rejects wrong size and wrong content, and never touches the source.
  File target=new File(d,"vad/silero_vad.onnx");File bad=file(d,"bad.onnx",(int)VadModel.SIZE);
  check(!VadModel.migrate(new File(d,"none"),target)&&!VadModel.migrate(file(d,"short",10),target),"no source");
  check(!VadModel.migrate(bad,target)&&!target.exists()&&bad.length()==VadModel.SIZE&&!new File(target.getPath()+".copy").exists(),"bad content");
  if(args.length>0){File good=new File(args[0]);check(VadModel.migrate(good,target)&&VadModel.ready(target)&&good.length()==VadModel.SIZE,"real file");check(VadModel.migrate(new File(d,"none"),target),"already there");}
  // WAV plan. Sizes: 100 bytes each, sessions 1..6, 2 locked, 7 without WAV.
  File s=new File(d,"s");s.mkdirs();for(int i=1;i<=6;i++){file(s,"capture-"+i+".srt",5);file(s,"capture-"+i+".srt.jsonl",5);file(s,"capture-"+i+".srt.wav",40);file(s,"capture-"+i+".srt.raw.wav",60);}file(s,"capture-7.srt",5);file(s,"imported.wav",999);
  check(WavStore.lock(base(s,2),true)&&WavStore.locked(base(s,2)),"lock");
  List<WavStore.Entry> all=WavStore.list(s);Set<File> none=Collections.emptySet();
  check(ids(all).equals("6 5 4 3 2 1")&&WavStore.total(all)==600,"list "+ids(all));
  check(ids(WavStore.plan(all,3,10000,none)).equals("1 3"),"count, oldest first, locked not counted: "+ids(WavStore.plan(all,3,10000,none)));
  check(ids(WavStore.plan(all,20,400,none)).equals("1 3"),"size");check(ids(WavStore.plan(all,20,600,none)).isEmpty(),"exact limit");
  check(ids(WavStore.plan(all,20,0,none)).equals("1 3 4 5"),"locked and newest stay over the limit");
  check(ids(WavStore.plan(all,3,0,new HashSet<>(Arrays.asList(base(s,1),base(s,4))))).equals("3 5"),"files in use");
  check(ids(WavStore.plan(all,5,500,none)).equals("1"),"one enough");
  check(WavStore.delete(base(s,2))==0&&WavStore.has(base(s,2)),"locked delete refused");
  check(WavStore.delete(base(s,1))==100&&!WavStore.has(base(s,1))&&base(s,1).isFile()&&new File(s,"capture-1.srt.jsonl").isFile(),"SRT and JSONL stay");
  check(new File(s,"imported.wav").length()==999&&SessionRecovery.sessions(s).size()==7,"others stay");
  check(WavStore.lock(base(s,2),false)&&!WavStore.locked(base(s,2)),"unlock");
  Map<String,Long> m=MemoryStatus.parse(new StringReader("Name:\tx\nVmRSS:\t  1200 kB\nRssAnon:\t 900 kB\nVmSwap:\t 0 kB\nVmRSSx: 5\n"));
  check(m.get("VmRSS")==1200&&m.get("RssAnon")==900&&m.get("VmSwap")==0&&m.size()==3,"memory "+m);
  System.out.println("V175Test passed");
 }
}
