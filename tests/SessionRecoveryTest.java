package dev.muns.opensuboverlay;
import java.io.*;import java.nio.file.Files;
public final class SessionRecoveryTest {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args)throws Exception{
 File dir=Files.createTempDirectory("recovery").toFile();try{
 File old=new File(dir,"capture-100.srt");File newer=new File(dir,"capture-200.srt");File side=SessionRecovery.side(newer,".raw.wav");
 Files.writeString(old.toPath(),"old");try(DiagnosticWav w=new DiagnosticWav(side,48000,2)){w.appendRaw(new short[]{1,2,3,4},4);}
 try(RandomAccessFile r=new RandomAccessFile(side,"rw")){r.seek(4);r.write(new byte[]{36,0,0,0});r.seek(40);r.writeInt(0);}
 check(SessionRecovery.sessions(dir).size()==2&&SessionRecovery.sessions(dir).get(0).equals(newer),"recover sidecar-only session");
 byte[] original=Files.readAllBytes(side.toPath());ByteArrayOutputStream out=new ByteArrayOutputStream();SessionRecovery.export(side,out,true);byte[] b=out.toByteArray();
 check(b.length==52&&SessionRecovery.le(b,4,4)==44&&SessionRecovery.le(b,40,4)==8,"repair stale header");
 check(java.util.Arrays.equals(original,Files.readAllBytes(side.toPath())),"preserve source");
 check(SessionRecovery.tail(old).equals("old"),"tail");
 }finally{for(File f:dir.listFiles())f.delete();dir.delete();}System.out.println("SessionRecoveryTest passed");
 }
}
