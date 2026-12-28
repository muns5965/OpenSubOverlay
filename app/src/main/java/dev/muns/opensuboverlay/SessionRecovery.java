package dev.muns.opensuboverlay;
import java.io.*;
import java.util.*;
final class SessionRecovery {
 static final String[] SUFFIXES={"",".jsonl",".timing.jsonl",".wav",".raw.wav",".status.txt"};
 static List<File> sessions(File folder){
  Set<String> names=new HashSet<>();File[] entries=folder.listFiles();if(entries!=null)for(File f:entries)if(f.isFile()&&f.getName().matches("capture-[0-9]+\\.srt(?:\\.jsonl|\\.timing\\.jsonl|\\.wav|\\.raw\\.wav|\\.status\\.txt)?")){String n=f.getName();names.add(n.substring(0,n.indexOf(".srt")+4));}
  List<File> list=new ArrayList<>();for(String n:names)list.add(new File(folder,n));list.sort((x,y)->Long.compare(time(y),time(x)));return list;
 }
 static long time(File f){try{return Long.parseLong(f.getName().substring(8,f.getName().indexOf(".srt")));}catch(Exception e){return 0;}}
 static File side(File base,String suffix){return new File(base.getPath()+suffix);}
 static String tail(File f)throws IOException{if(!f.isFile())return "";try(RandomAccessFile r=new RandomAccessFile(f,"r")){long pos=Math.max(0,r.length()-24000);r.seek(pos);byte[] b=new byte[(int)(r.length()-pos)];r.readFully(b);int start=0;if(pos>0){while(start<b.length&&b[start]!=10)start++;if(start<b.length)start++;}return new String(b,start,b.length-start,java.nio.charset.StandardCharsets.UTF_8);}}
 // Whole status log without the periodic lines, so long sessions keep both START and the summary.
 static String events(File f)throws IOException{if(!f.isFile())return "";StringBuilder b=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(f),java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null)if(!line.contains(" HEARTBEAT ")&&!line.contains(" MEMORY "))b.append(line).append('\n');}return b.toString();}
 static int le(byte[] b,int p,int n){int v=0;for(int i=0;i<n;i++)v|=(b[p+i]&255)<<(8*i);return v;}
 static void set(byte[] b,int p,int v){for(int i=0;i<4;i++)b[p+i]=(byte)(v>>>(8*i));}
 static boolean tag(byte[] b,int p,String s){for(int i=0;i<s.length();i++)if(b[p+i]!=(byte)s.charAt(i))return false;return true;}
 // Our writer uses fixed 44-byte PCM headers. Repair only in exported copy;
 // never alter the original, and never guess format for an unknown header.
 static long export(File src,OutputStream out,boolean wav)throws IOException{
  try(InputStream in=new BufferedInputStream(new FileInputStream(src))){
   long remaining=src.length();if(wav){byte[] h=new byte[44];new DataInputStream(in).readFully(h);int channels=le(h,22,2),rate=le(h,24,4),align=le(h,32,2);
    if(!tag(h,0,"RIFF")||!tag(h,8,"WAVE")||!tag(h,12,"fmt ")||le(h,16,4)!=16||le(h,20,2)!=1||!tag(h,36,"data")||le(h,34,2)!=16||(channels!=1&&channels!=2)||(rate!=16000&&rate!=48000)||align!=channels*2||le(h,28,4)!=rate*align)throw new IOException("Unknown WAV header; original preserved");
    long size=remaining-44;size-=size%align;if(size<0||size>0xffffffffL-36)throw new IOException("WAV size");set(h,4,(int)(36+size));set(h,40,(int)size);out.write(h);remaining=size;
   }
   byte[] b=new byte[65536];long copied=0;while(remaining>0){int n=in.read(b,0,(int)Math.min(b.length,remaining));if(n<0)throw new EOFException("File shortened");out.write(b,0,n);remaining-=n;copied+=n;}return copied;
  }
 }
}
