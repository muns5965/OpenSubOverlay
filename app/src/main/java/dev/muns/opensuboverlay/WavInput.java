package dev.muns.opensuboverlay;
import java.io.*;
// Streaming PCM reader; supports ordinary RIFF chunks and our interrupted 44-byte WAV.
final class WavInput implements AutoCloseable {
 private final RandomAccessFile file;final int rate,channels;final long samples;private long remaining;private byte[] bytes=new byte[0];
 private static long u32(RandomAccessFile f)throws IOException{return Integer.toUnsignedLong(Integer.reverseBytes(f.readInt()));}
 private static int u16(RandomAccessFile f)throws IOException{return Short.toUnsignedInt(Short.reverseBytes(f.readShort()));}
 private static String tag(RandomAccessFile f)throws IOException{byte[] b=new byte[4];f.readFully(b);return new String(b,java.nio.charset.StandardCharsets.US_ASCII);}
 WavInput(File path,boolean recover)throws IOException{
  file=new RandomAccessFile(path,"r");int sr=0,ch=0,align=0;long size=-1;
  try{if(!tag(file).equals("RIFF"))throw new IOException("RIFF required");u32(file);if(!tag(file).equals("WAVE"))throw new IOException("WAVE required");
   while(file.getFilePointer()+8<=file.length()){String t=tag(file);long n=u32(file),pos=file.getFilePointer();
    if(t.equals("fmt ")){if(n<16||n>file.length()-pos)throw new IOException("fmt length");int pcm=u16(file);ch=u16(file);sr=(int)u32(file);long byteRate=u32(file);align=u16(file);int bits=u16(file);if(pcm!=1||bits!=16||(ch!=1&&ch!=2)||(sr!=16000&&sr!=48000)||align!=ch*2||byteRate!=sr*align)throw new IOException("PCM16 16/48kHz mono/stereo only");}
    if(t.equals("data")){if(sr==0)throw new IOException("missing fmt");long available=file.length()-pos;size=recover&&pos==44?available:Math.min(n,available);size-=size%align;break;}
    long next=pos+n+(n&1);if(next>file.length())throw new IOException("truncated chunk");file.seek(next);
   }
   if(size<=0)throw new IOException("empty WAV");rate=sr;channels=ch;samples=size/2;remaining=samples;
  }catch(IOException|RuntimeException ex){file.close();throw ex;}
 }
 int read(short[] out)throws IOException{if(remaining==0)return -1;int n=(int)Math.min(remaining,out.length);n-=n%channels;if(n==0)throw new IOException("unaligned buffer");if(bytes.length<n*2)bytes=new byte[n*2];file.readFully(bytes,0,n*2);for(int i=0;i<n;i++)out[i]=(short)((bytes[i*2]&255)|(bytes[i*2+1]<<8));remaining-=n;return n;}
 // Returned text contains a literal %, so it must never be used as a format string.
 static String progress(boolean fast,int pass,int repeats,long done,long total){return (fast?"WAV 고속 ":"WAV 실시간 ")+pass+"/"+repeats+" | "+String.format(java.util.Locale.US,"%.1f",100.0*done/total)+"%\n";}
 public void close()throws IOException{file.close();}
}
