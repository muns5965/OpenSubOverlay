package dev.muns.opensuboverlay;
import com.sun.net.httpserver.HttpServer;
import java.io.*;import java.net.InetSocketAddress;import java.nio.file.*;import java.util.*;import java.util.concurrent.atomic.*;
public final class V17Test {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static String failure(String url,File t,int size,String sha,boolean cancel){try{ModelDownload.fetch(url,t,size,sha,(p,d,n)->{},()->cancel);return null;}catch(Exception e){return String.valueOf(e.getMessage());}}
 public static void main(String[] args)throws Exception{
  for(String s:new String[]{"うん","うん。"," うん ","うん！"})check(CaptionFilter.apply(s,1).isEmpty()&&CaptionFilter.apply(s,2).isEmpty()&&CaptionFilter.apply(s,0).equals(s),"noise "+s);
  for(String s:new String[]{"あっ","ああ","はい。","えっ?","うーん","んー","うんうん","あっあっ"})check(CaptionFilter.apply(s,1).equals(s)&&CaptionFilter.apply(s,2).isEmpty(),"interjection "+s);
  for(String s:new String[]{"うん、そうだ","はい、行きます","さあ","うわっ","いいえ","運","うんざり","今だ!",""})for(int level=0;level<3;level++)check(CaptionFilter.apply(s,level).equals(s),"speech "+s);
  long t=System.nanoTime();CaptionFilter.apply("あ".repeat(5000)+"x",2);check(System.nanoTime()-t<1_000_000_000L,"no backtracking blow-up");

  byte[] data=new byte[300000];new Random(1).nextBytes(data);AtomicReference<String> range=new AtomicReference<>();AtomicInteger mode=new AtomicInteger();
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/m",x->{String r=x.getRequestHeaders().getFirst("Range");range.set(r);int m=mode.get();
   if(m==429){x.sendResponseHeaders(429,-1);x.close();return;}
   int from=r==null||m==1?0:Integer.parseInt(r.substring(6,r.length()-1));if(from>0)x.getResponseHeaders().set("Content-Range","bytes "+(m==2?0:from)+"-"+(data.length-1)+"/"+data.length);
   int n=m==3?100000:data.length-from;x.sendResponseHeaders(from>0?206:200,m==3?0:n);try(OutputStream o=x.getResponseBody()){o.write(data,from,n);}});
  server.start();String url="http://127.0.0.1:"+server.getAddress().getPort()+"/m";Path dir=Files.createTempDirectory("dl");File f=new File(dir.toFile(),"m.onnx"),part=ModelDownload.part(f),ref=new File(dir.toFile(),"ref");Files.write(ref.toPath(),data);
  String sha=ModelDownload.sha256(ref,data.length,(p,d,n)->{},()->false);int size=data.length;
  check(failure(url,f,size,sha,false)==null&&Arrays.equals(Files.readAllBytes(f.toPath()),data)&&!part.exists(),"full download");
  f.delete();Files.write(part.toPath(),Arrays.copyOf(data,120000));check(failure(url,f,size,sha,false)==null&&"bytes=120000-".equals(range.get())&&Arrays.equals(Files.readAllBytes(f.toPath()),data),"resume");
  f.delete();mode.set(1);Files.write(part.toPath(),new byte[50000]);check(failure(url,f,size,sha,false)==null&&Arrays.equals(Files.readAllBytes(f.toPath()),data),"server without ranges restarts");
  f.delete();mode.set(2);Files.write(part.toPath(),new byte[50]);check("Invalid Range".equals(failure(url,f,size,sha,false))&&!f.exists(),"wrong range");
  part.delete();mode.set(3);check(failure(url,f,size,sha,false).contains("이어받기")&&part.length()==100000&&!f.exists(),"connection lost keeps part");
  mode.set(0);check(failure(url,f,size,sha,false)==null,"continues after loss");f.delete();
  mode.set(429);check(failure(url,f,size,sha,false).contains("제한"),"rate limit");
  mode.set(0);Files.write(part.toPath(),new byte[1000]);check(failure(url,f,size,sha,false).contains("체크섬")&&!part.exists()&&!f.exists(),"corrupt part removed");
  check(failure(url,f,size,sha,true).contains("중지")&&!f.exists(),"cancel");server.stop(0);
  System.out.println("V17Test passed");
 }
}
