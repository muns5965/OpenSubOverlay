package dev.muns.opensuboverlay;
import java.io.*;
// PCM16 mono at 16 kHz, one sample per ASR input frame. Capture-thread owned.
final class DiagnosticWav implements AutoCloseable {
 static final long MAX_FRAMES=16000L*60*120;
 private final RandomAccessFile file;
 private final byte[] bytes=new byte[4096];
 private long frames;
 DiagnosticWav(File path)throws IOException{
  file=new RandomAccessFile(path,"rw");
  try{file.setLength(0);header(0);}catch(IOException e){file.close();throw e;}
 }
 private void le(int v,int n)throws IOException{for(int k=0;k<n;k++)file.write(v>>>(8*k));}
 private void header(long count)throws IOException{
  file.seek(0);file.writeBytes("RIFF");le((int)(36+count*2),4);file.writeBytes("WAVEfmt ");le(16,4);le(1,2);le(1,2);le(16000,4);le(32000,4);le(2,2);le(16,2);file.writeBytes("data");le((int)(count*2),4);
 }
 void append(float[] samples,int n)throws IOException{
  if(n<0||n>samples.length||frames+n>MAX_FRAMES)throw new IOException("WAV diagnostic size limit (120 min)");
  for(int pos=0;pos<n;){int len=Math.min(bytes.length/2,n-pos);
   for(int k=0;k<len;k++){float x=samples[pos+k];int v=Math.max(-32768,Math.min(32767,Math.round(x*32768f)));bytes[k*2]=(byte)v;bytes[k*2+1]=(byte)(v>>>8);}
   file.write(bytes,0,len*2);frames+=len;pos+=len;
  }
 }
 long frames(){return frames;}
 public void close()throws IOException{try{file.setLength(44+frames*2);header(frames);}finally{file.close();}}
}
