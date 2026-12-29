package dev.muns.opensuboverlay;
import java.io.*;import java.util.function.BooleanSupplier;
// Silero VAD, needed by every recognition model, so it has its own folder. It used to live in the SenseVoice folder,
// where deleting SenseVoice removed it. No Android classes, so it is tested on the JVM.
final class VadModel {
 static final long SIZE=643854L;static final String SHA="9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6";
 private static final String URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx";
 static boolean ready(File target){return target.length()==SIZE;}
 // Copies an earlier installation and checks the copy before it is used. The old file stays, also for older app versions.
 static synchronized boolean migrate(File old,File target){
  if(ready(target))return true;if(old.length()!=SIZE)return false;
  File copy=new File(target.getPath()+".copy");try{
   File dir=target.getParentFile();if(!dir.isDirectory()&&!dir.mkdirs())return false;
   try(InputStream in=new FileInputStream(old);FileOutputStream out=new FileOutputStream(copy)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);out.getFD().sync();}
   return ModelDownload.valid(copy,SIZE,SHA,(p,d,t)->{},()->false)&&copy.renameTo(target);
  }catch(Exception e){return false;}finally{copy.delete();}
 }
 static synchronized void ensure(File old,File target,ModelDownload.Progress progress,BooleanSupplier cancelled)throws Exception{
  if(migrate(old,target))return;File dir=target.getParentFile();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("음성 감지 모델 폴더 생성 실패");
  target.delete();ModelDownload.fetch(URL,target,SIZE,SHA,progress,cancelled);
 }
}
