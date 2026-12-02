package dev.muns.opensuboverlay;
import android.content.Context;
import java.io.*;import java.net.*;import java.security.*;import java.util.Locale;
import org.apache.commons.compress.archivers.tar.*;import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
final class SpeakerModels {
 static volatile boolean busy;static volatile String status="";static volatile long done,total;
 static File dir(Context c){return new File(c.getFilesDir(),"speaker-models");}
 static File segmentation(Context c){return new File(dir(c),"segmentation.onnx");}
 static File embedding(Context c){return new File(dir(c),"embedding.onnx");}
 static boolean ready(Context c){return new File(dir(c),"verified").isFile()&&segmentation(c).length()>1000000&&embedding(c).length()==28281165L;}
 static synchronized void download(Context c){if(busy||ready(c)||ProbeService.active||ModelStore.busy)return;busy=true;Context ctx=c.getApplicationContext();new Thread(()->{File d=dir(ctx);try{d.mkdirs();new File(d,"verified").delete();
 File archive=new File(d,"segmentation.tar.bz2");
 fetch("https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-segmentation-models/sherpa-onnx-pyannote-segmentation-3-0.tar.bz2",archive,6958444L,null,"Pyannote");
 status="Pyannote 압축 해제";boolean found=false;try(TarArchiveInputStream in=new TarArchiveInputStream(new BZip2CompressorInputStream(new BufferedInputStream(new FileInputStream(archive))))){TarArchiveEntry en;byte[] buf=new byte[65536];while((en=in.getNextTarEntry())!=null){if(!en.isFile()||!new File(en.getName()).getName().equals("model.onnx"))continue;if(en.getSize()>30000000||found)throw new IOException("invalid segmentation archive");try(OutputStream out=new FileOutputStream(segmentation(ctx))){int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}found=true;}}
 if(!found||segmentation(ctx).length()<1000000)throw new IOException("segmentation model missing");
 archive.delete();
 fetch("https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/3dspeaker_speech_campplus_sv_zh_en_16k-common_advanced.onnx",embedding(ctx),28281165L,"53cab20ba8f2eb2f6e2d89ecc18e88ef3222169b61b4419cbc13666744a4574b","3D-Speaker");
 try(FileOutputStream out=new FileOutputStream(new File(d,"verified"))){out.write(1);}status="화자 모델 설치 완료";
 }catch(Exception ex){status="화자 모델 오류: "+ex.getMessage();}finally{busy=false;}},"speaker-download").start();}
 private static void fetch(String url,File target,long size,String hash,String label)throws Exception{File tmp=new File(target.getPath()+".part");done=0;total=size;status=label+" 다운로드";HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();conn.setConnectTimeout(20000);conn.setReadTimeout(30000);MessageDigest md=MessageDigest.getInstance("SHA-256");try{if(conn.getResponseCode()!=200)throw new IOException("HTTP "+conn.getResponseCode());try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){done+=n;if(done>size)throw new IOException("size overflow");md.update(b,0,n);out.write(b,0,n);}}}finally{conn.disconnect();}StringBuilder hex=new StringBuilder();for(byte x:md.digest())hex.append(String.format(Locale.US,"%02x",x&255));if(done!=size||(hash!=null&&!hash.equals(hex.toString()))){tmp.delete();throw new IOException("model size/hash mismatch");}if(!tmp.renameTo(target))throw new IOException("model rename failed");}
}
