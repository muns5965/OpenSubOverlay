package dev.muns.opensuboverlay;
import java.io.*;import java.nio.file.Files;
public final class WavInputTest{
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args)throws Exception{File f=File.createTempFile("wav-input",".wav");try{
 try(DiagnosticWav w=new DiagnosticWav(f,48000,2)){w.appendRaw(new short[]{1,-2,32767,-32768,3,4},6);}
 try(WavInput w=new WavInput(f,false)){short[] x=new short[4];check(w.rate==48000&&w.channels==2&&w.samples==6,"format");check(w.read(x)==4&&x[1]==-2&&x[3]==-32768,"samples");check(w.read(x)==2&&x[0]==3&&w.read(x)==-1,"tail");}
 try(RandomAccessFile r=new RandomAccessFile(f,"rw")){r.seek(40);r.writeInt(0);}
 try(WavInput w=new WavInput(f,true)){check(w.samples==6,"recover stale length");}
 }finally{f.delete();}System.out.println("WavInputTest passed");}
}
