package dev.muns.opensuboverlay;
import android.content.Context;
import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.Files;
// Optional Japanese model (NVIDIA parakeet-tdt_ctc-0.6b-ja, CC BY 4.0, int8 CTC export by the sherpa-onnx author).
// Pinned to one Hugging Face commit: the archive of the same name on GitHub is replaced from time to time.
final class ParakeetModel {
 private static final String BASE="https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt_ctc-0.6b-ja-35000-int8/resolve/bef18eb066808c90bd0f5df5be685767b0732de8/";
 private static final String SHA="3addd00ef5bd1742078389e540b77394e4a508bdf2f4c9ad1b4a76d93e76598e",TOKENS_SHA="732f64c53909f2620c713f4106b487d92e6f54a6915b3cd3d1dbd32f9f4f392a";
 static final long SIZE=655542604L,TOKENS_SIZE=28557L;
 static volatile boolean busy;private static volatile boolean cancel;static volatile String status="";static volatile long done;
 static File dir(Context c){return new File(c.getFilesDir(),"parakeet-ja-35000-int8");}
 private static File model(Context c){return new File(dir(c),"model.int8.onnx");}
 private static File tokens(Context c){return new File(dir(c),"tokens.txt");}
 static boolean ready(Context c){return new File(dir(c),"verified").isFile()&&model(c).length()==SIZE&&tokens(c).length()==TOKENS_SIZE;}
 static boolean installed(Context c){return ready(c)&&ModelStore.vadReady(c);}
 static boolean needsCheck(Context c){return !ready(c)&&model(c).length()==SIZE;}
 static long partial(Context c){return ModelDownload.part(model(c)).length();}
 static void stop(){cancel=true;}
 static synchronized void download(Context c){if(busy||installed(c))return;busy=true;cancel=false;done=partial(c);status="연결 준비";Context ctx=c.getApplicationContext();new Thread(()->{File d=dir(ctx);try{
  ModelStore.ensureVad(ctx,(phase,n,total)->status="음성 감지 모델 "+phase,()->cancel);if(ready(ctx)){status="설치 완료";return;}
  d.mkdirs();new File(d,"verified").delete();if(d.getUsableSpace()<SIZE-partial(ctx)+200000000L)throw new IOException("저장공간 부족 (약 860MB 필요)");
  ModelDownload.Progress p=(phase,n,total)->{status=phase;if(total==SIZE)done=n;};
  // Files already in place are checked again: the right size alone does not prove the content.
  keepIfValid(tokens(ctx),TOKENS_SIZE,TOKENS_SHA,p);keepIfValid(model(ctx),SIZE,SHA,p);
  if(tokens(ctx).length()!=TOKENS_SIZE)ModelDownload.fetch(BASE+"tokens.txt",tokens(ctx),TOKENS_SIZE,TOKENS_SHA,p,()->cancel);
  if(model(ctx).length()!=SIZE)ModelDownload.fetch(BASE+"model.int8.onnx",model(ctx),SIZE,SHA,p,()->cancel);
  Files.write(new File(d,"verified").toPath(),SHA.getBytes(StandardCharsets.UTF_8));status="설치 완료";
 }catch(Exception e){status=e instanceof ModelDownload.Cancelled?e.getMessage():"다운로드 실패: "+e.getMessage();done=partial(ctx);}finally{busy=false;}},"parakeet-download").start();}
 private static void keepIfValid(File f,long size,String sha,ModelDownload.Progress p)throws Exception{if(f.isFile()&&!ModelDownload.valid(f,size,sha,p,()->cancel)&&!f.delete())throw new IOException("손상된 모델 파일 삭제 실패");}
 static synchronized void delete(Context c){if(busy||ProbeService.active)return;File[] files=dir(c).listFiles();if(files!=null)for(File f:files)f.delete();done=0;status="삭제됨";}
 // The native library ends the whole process on a load failure, so Java cannot catch it.
 // A marker left behind means that the last load never finished.
 private static File marker(Context c){return new File(c.getFilesDir(),"parakeet-loading");}
 static void loadBegin(Context c)throws IOException{try(FileOutputStream out=new FileOutputStream(marker(c))){out.write(1);out.getFD().sync();}}
 static void loadEnd(Context c){marker(c).delete();}
 // After such a failure the files must pass the SHA-256 check again before the next use.
 static boolean loadFailed(Context c){boolean failed=marker(c).delete();if(failed){new File(dir(c),"verified").delete();status="재검증 필요";}return failed;}
}
