package dev.muns.opensuboverlay;
import java.util.*;
final class SubtitleSplitter {
 static final class Cue {final long start,end;final String text;Cue(long s,long e,String t){start=s;end=e;text=t;}}
 static String norm(String s){return s.replace('▁',' ').replaceAll("\\s+","");}
 static boolean boundary(int c){return "。！？!?．.".indexOf(c)>=0;}
 static List<Cue> split(String text,String[] tokens,float[] times,long start,long end,boolean valid){
  List<Cue> fallback=Collections.singletonList(new Cue(start,end,text));
  if(!valid||tokens==null||times==null||tokens.length!=times.length||tokens.length<2||end<=start)return fallback;
  StringBuilder joined=new StringBuilder();ArrayList<Integer> offsets=new ArrayList<>();
  for(String token:tokens){if(token==null)return fallback;joined.append(norm(token));offsets.add(joined.length());}
  String normalized=norm(text);if(!normalized.equals(joined.toString())||normalized.isEmpty())return fallback;
  // Map exact non-space characters back to original text, retaining its whitespace.
  int[] map=new int[normalized.length()+1];int k=0;for(int i=0;i<text.length();i++){if(Character.isWhitespace(text.charAt(i))||text.charAt(i)=='▁')continue;if(k>=normalized.length())return fallback;map[k++]=i;}if(k!=normalized.length())return fallback;map[k]=text.length();
  ArrayList<Cue> cues=new ArrayList<>();int first=0,from=0;long cueStart=start;
  for(int i=0;i<tokens.length;i++){
   int to=offsets.get(i);if(to<=from)continue;boolean last=i==tokens.length-1;
   long next=last?end:Math.min(end,start+Math.round(times[i+1]*16000.0));long tokenEnd=Math.min(end,start+Math.round(times[i]*16000.0)+1920);
   boolean sentence=boundary(normalized.charAt(to-1));
   boolean gap=!last&&times[i+1]-times[i]>=0.45f;
   boolean longCue=next-cueStart>=64000||normalized.codePointCount(from,to)>=46;
   // Only cut at observed token boundaries; never distribute time by character count.
   // Keep trailing punctuation and empty tokens with the preceding text.
   if(!last){String following=norm(tokens[i+1]);if(following.isEmpty()||following.codePoints().allMatch(cp->{
    int type=Character.getType(cp);return type==Character.CONNECTOR_PUNCTUATION||type==Character.DASH_PUNCTUATION||type==Character.END_PUNCTUATION||type==Character.FINAL_QUOTE_PUNCTUATION||type==Character.OTHER_PUNCTUATION;
   }))continue;}
   if(!last&&!(sentence||gap||longCue))continue;
   if(!last&&next-cueStart<8000)continue;
   if(!last&&next<=cueStart)continue;
   long cueEnd=last?end:Math.min(next,Math.max(cueStart+1,tokenEnd));
   String part=text.substring(map[from],map[to]).trim();
   if(part.isEmpty()||!part.codePoints().anyMatch(Character::isLetterOrDigit))continue;
   cues.add(new Cue(cueStart,cueEnd,part));from=to;first=i+1;cueStart=next;
  }
  if(from!=normalized.length()||cues.size()<2)return fallback;
  StringBuilder check=new StringBuilder();long prev=start;for(Cue cue:cues){if(cue.start<prev||cue.end<=cue.start||cue.end>end)return fallback;check.append(norm(cue.text));prev=cue.end;}return check.toString().equals(normalized)?cues:fallback;
 }
}
