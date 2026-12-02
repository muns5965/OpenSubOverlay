package dev.muns.opensuboverlay;
import android.content.Context;
import java.io.*;import java.net.*;import java.security.*;import java.util.Locale;
import org.apache.commons.compress.archivers.tar.*;import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
public final class ModelStore {
 static final String URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2024-07-17.tar.bz2";
 static final String SHA="7d1efa2138a65b0b488df37f8b89e3d91a60676e416f515b952358d83dfd347e";
 static final long SIZE=163002883L;
 static volatile String status=""; static volatile boolean busy=false;
 static final class Progress {
  final String phase; final long done,total; final boolean indeterminate;
  Progress(String p,long d,long t,boolean i){phase=p;done=d;total=t;indeterminate=i;}
 }
 static volatile Progress progress=new Progress("대기",0,SIZE,false);
 static void update(String phase,long done,long total,boolean indeterminate){progress=new Progress(phase,done,total,indeterminate);}
 static Progress snapshot(Context c){if(speechReady(c)&&!busy)return new Progress("설치 완료",SIZE,SIZE,false);Progress p=progress;if(!busy&&p.phase.equals("대기"))return new Progress("다운로드 대기",Math.min(SIZE,new File(dir(c),"download.part").length()),SIZE,false);return p;}

 static File dir(Context c){return new File(c.getFilesDir(),"sensevoice-20240717-int8");}
 static boolean ready(Context c){File d=dir(c);return new File(d,"verified").isFile()&&new File(d,"model.int8.onnx").length()>1000000&&new File(d,"tokens.txt").length()>0;}
 static File vadFile(Context c){return new File(dir(c),"silero_vad.onnx");}
 static boolean speechReady(Context c){return ready(c)&&vadFile(c).length()==643854;}
 static void ensureVad(Context c)throws Exception{
  File target=vadFile(c);if(target.length()==643854)return;
  update("Silero VAD 다운로드",0,643854,false);status="발화 검출 모델 다운로드";
  File tmp=new File(dir(c),"vad.part");HttpURLConnection conn=(HttpURLConnection)new java.net.URL("https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx").openConnection();conn.setConnectTimeout(20000);conn.setReadTimeout(30000);
  MessageDigest md=MessageDigest.getInstance("SHA-256");long done=0;
  try{if(conn.getResponseCode()!=200)throw new IOException("VAD HTTP "+conn.getResponseCode());
   try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){done+=n;if(done>643854)throw new IOException("VAD size");md.update(b,0,n);out.write(b,0,n);update("Silero VAD 다운로드",done,643854,false);}}
  }finally{conn.disconnect();}
  StringBuilder hex=new StringBuilder();for(byte x:md.digest())hex.append(String.format(Locale.US,"%02x",x&255));
  if(done!=643854||!hex.toString().equals("9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6")){tmp.delete();throw new IOException("VAD SHA-256 불일치");}
  if(!tmp.renameTo(target))throw new IOException("VAD 설치 실패");
 }
 static synchronized void download(Context c){if(busy||speechReady(c)||ProbeService.active)return;busy=true;update("연결 준비",Math.min(SIZE,new File(dir(c),"download.part").length()),SIZE,false);Context ctx=c.getApplicationContext();new Thread(()->{
 File d=dir(ctx),part=new File(d,"download.part");
 try{d.mkdirs();if(ready(ctx)){ensureVad(ctx);status="모델 설치 완료";update("설치 완료",SIZE,SIZE,false);return;} if(d.getUsableSpace()<400000000L)throw new IOException("저장공간 400MB 이상 필요");
 long offset=part.length();if(offset>SIZE){part.delete();offset=0;}
 update("다운로드",offset,SIZE,false);if(offset<SIZE){HttpURLConnection conn=(HttpURLConnection)new java.net.URL(URL).openConnection();conn.setConnectTimeout(20000);conn.setReadTimeout(30000);if(offset>0)conn.setRequestProperty("Range","bytes="+offset+"-");int code=conn.getResponseCode();if(code!=200&&code!=206)throw new IOException("HTTP "+code);if(code==200)offset=0;else if(!("bytes "+offset+"-").equals(conn.getHeaderField("Content-Range")==null?"":conn.getHeaderField("Content-Range").substring(0,Math.min(("bytes "+offset+"-").length(),conn.getHeaderField("Content-Range").length()))))throw new IOException("Invalid Range");
 update("다운로드",offset,SIZE,false);try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(part,offset>0)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){out.write(b,0,n);offset+=n;if(offset>SIZE)throw new IOException("size overflow");update("다운로드",offset,SIZE,false);status=String.format(Locale.US,"모델 다운로드 %.1f%% (%d / %d MB)",offset*100.0/SIZE,offset/1000000,SIZE/1000000);}}finally{conn.disconnect();}}
 status="SHA-256 검증 중";update("SHA-256 검증",0,SIZE,false);MessageDigest md=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(part)){byte[] b=new byte[65536];int n;long checked=0;while((n=in.read(b))!=-1){md.update(b,0,n);checked+=n;update("SHA-256 검증",checked,SIZE,false);}}
 StringBuilder hex=new StringBuilder();for(byte b:md.digest())hex.append(String.format(Locale.US,"%02x",b&255));if(part.length()!=SIZE||!SHA.equals(hex.toString())){part.delete();throw new IOException("모델 체크섬 불일치");}
 status="모델 설치 중";update("압축 해제 및 설치",0,0,true);try(TarArchiveInputStream in=new TarArchiveInputStream(new BZip2CompressorInputStream(new BufferedInputStream(new FileInputStream(part))))){TarArchiveEntry e;byte[] b=new byte[65536];while((e=in.getNextTarEntry())!=null){String name=new File(e.getName()).getName();if(!e.isFile()||(!name.equals("model.int8.onnx")&&!name.equals("tokens.txt")))continue;if(e.getSize()>400000000L)throw new IOException("Oversize entry");try(OutputStream out=new FileOutputStream(new File(d,name))){int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}}
 if(new File(d,"model.int8.onnx").length()<1000000||new File(d,"tokens.txt").length()==0)throw new IOException("모델 파일 누락");
 try(FileOutputStream out=new FileOutputStream(new File(d,"verified"))){out.write(SHA.getBytes(java.nio.charset.StandardCharsets.UTF_8));}part.delete();ensureVad(ctx);status="모델 설치 완료";update("설치 완료",SIZE,SIZE,false);
 }catch(Exception e){status="다운로드 실패: "+e.getMessage();update("실패 · 다시 다운로드 가능",Math.min(SIZE,part.length()),SIZE,false);}finally{busy=false;}
 },"model-download").start();}
 static synchronized void delete(Context c){if(busy||ProbeService.active)return;File[] files=dir(c).listFiles();if(files!=null)for(File f:files)f.delete();status="모델 삭제됨";update("다운로드 대기",0,SIZE,false);}
}
