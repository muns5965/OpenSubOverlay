package dev.muns.opensuboverlay;
import java.io.*;import java.util.*;
// Resident memory from /proc/self/status in KB. Anon is memory the app allocated, such as model weights that were read
// into buffers; File is mapped files, such as libraries, which Android can drop again.
final class MemoryStatus {
 static final String[] KEYS={"VmRSS","RssAnon","RssFile","VmSwap"};
 static Map<String,Long> parse(Reader in)throws IOException{Map<String,Long> m=new LinkedHashMap<>();BufferedReader r=new BufferedReader(in);String l;while((l=r.readLine())!=null)for(String k:KEYS)if(l.startsWith(k+":"))try{m.put(k,Long.parseLong(l.replaceAll("[^0-9]","")));}catch(NumberFormatException ignored){}return m;}
 static Map<String,Long> read(){try(Reader r=new FileReader("/proc/self/status")){return parse(r);}catch(IOException e){return Collections.emptyMap();}}
}
