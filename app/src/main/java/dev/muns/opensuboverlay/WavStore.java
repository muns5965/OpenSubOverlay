package dev.muns.opensuboverlay;
import java.io.*;import java.util.*;
// Recorded WAV files by session. Only .wav and .raw.wav are ever deleted; SRT, JSONL and logs stay.
// An imported WAV lies outside this folder and is never part of a plan.
final class WavStore {
 static final String[] WAVS={".raw.wav",".wav"};static final String LOCK=".keep";
 static final class Entry{final File base;final long bytes;final boolean locked;Entry(File f,long b,boolean l){base=f;bytes=b;locked=l;}}
 static long bytes(File base){long n=0;for(String s:WAVS)n+=SessionRecovery.side(base,s).length();return n;}
 static boolean has(File base){for(String s:WAVS)if(SessionRecovery.side(base,s).isFile())return true;return false;}
 // Newest first.
 static List<Entry> list(File folder){List<Entry> r=new ArrayList<>();for(File b:SessionRecovery.sessions(folder))if(has(b))r.add(new Entry(b,bytes(b),locked(b)));return r;}
 static boolean locked(File base){return SessionRecovery.side(base,LOCK).isFile();}
 static boolean lock(File base,boolean on){File f=SessionRecovery.side(base,LOCK);if(!on)return !f.exists()||f.delete();try(FileOutputStream o=new FileOutputStream(f)){o.write(1);return true;}catch(IOException e){return false;}}
 static long total(List<Entry> l){long n=0;for(Entry e:l)n+=e.bytes;return n;}
 // Oldest first. keep counts unlocked sessions; limit is for everything, but a locked session is never chosen even if
 // the limit then stays exceeded. The newest recording and the files in use are never chosen either.
 static List<Entry> plan(List<Entry> newestFirst,int keep,long limit,Set<File> inUse){
  List<Entry> out=new ArrayList<>();long left=total(newestFirst);int open=0;List<Entry> free=new ArrayList<>();
  for(int i=0;i<newestFirst.size();i++){Entry e=newestFirst.get(i);if(e.locked)continue;open++;if(i==0||inUse.contains(e.base))continue;if(open>keep){out.add(e);left-=e.bytes;}else free.add(e);}
  Collections.reverse(out);for(int i=free.size()-1;i>=0&&left>limit;i--){out.add(free.get(i));left-=free.get(i).bytes;}
  return out;
 }
 // Checks the lock again right before deleting. Returns the bytes freed.
 static long delete(File base){if(locked(base))return 0;long n=0;for(String s:WAVS){File f=SessionRecovery.side(base,s);long size=f.length();if(f.isFile()&&f.delete())n+=size;}return n;}
}
