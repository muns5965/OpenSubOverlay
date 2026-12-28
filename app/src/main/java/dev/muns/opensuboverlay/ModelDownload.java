package dev.muns.opensuboverlay;
import java.io.*;import java.net.*;import java.security.*;import java.util.Locale;import java.util.function.BooleanSupplier;
// Resumable download of one file with fixed size and SHA-256. No Android classes, so it is tested on the JVM.
final class ModelDownload {
 interface Progress{void update(String phase,long done,long total);}
 static final class Cancelled extends IOException{Cancelled(){super("중지됨 (이어받기 가능)");}}
 static File part(File target){return new File(target.getPath()+".part");}
 static void fetch(String url,File target,long size,String sha,Progress progress,BooleanSupplier cancelled)throws Exception{
  File part=part(target);long offset=part.length();if(offset>size){part.delete();offset=0;}
  if(offset<size){
   HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();conn.setConnectTimeout(20000);conn.setReadTimeout(30000);conn.setRequestProperty("Accept-Encoding","identity");
   try{
    if(offset>0)conn.setRequestProperty("Range","bytes="+offset+"-");int code=conn.getResponseCode();
    if(code==429)throw new IOException("서버 요청 제한 (잠시 후 다시 시도)");if(code!=200&&code!=206)throw new IOException("HTTP "+code);
    if(code==200)offset=0;else{String range=conn.getHeaderField("Content-Range");if(range==null||!range.startsWith("bytes "+offset+"-"))throw new IOException("Invalid Range");}
    try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(part,offset>0)){
     byte[] b=new byte[65536];int n;progress.update("다운로드",offset,size);
     while((n=in.read(b))!=-1){if(cancelled.getAsBoolean())throw new Cancelled();if(offset+n>size)throw new IOException("size overflow");out.write(b,0,n);offset+=n;progress.update("다운로드",offset,size);}
    }
   }finally{conn.disconnect();}
   if(offset!=size)throw new IOException("연결 끊김 (이어받기 가능)");
  }
  String actual=sha256(part,size,progress,cancelled);
  if(!sha.equals(actual)){part.delete();throw new IOException("모델 체크섬 불일치 (처음부터 다시 받기 필요)");}
  if(!part.renameTo(target))throw new IOException("모델 파일 이동 실패");
 }
 static boolean valid(File f,long size,String sha,Progress progress,BooleanSupplier cancelled)throws Exception{return f.length()==size&&sha.equals(sha256(f,size,progress,cancelled));}
 static String sha256(File f,long size,Progress progress,BooleanSupplier cancelled)throws Exception{
  MessageDigest md=MessageDigest.getInstance("SHA-256");long done=0;try(InputStream in=new FileInputStream(f)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){if(cancelled.getAsBoolean())throw new Cancelled();md.update(b,0,n);done+=n;progress.update("SHA-256 검증",done,size);}}
  StringBuilder hex=new StringBuilder();for(byte x:md.digest())hex.append(String.format(Locale.US,"%02x",x&255));return hex.toString();
 }
}
