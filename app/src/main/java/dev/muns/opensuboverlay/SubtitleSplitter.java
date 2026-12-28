package dev.muns.opensuboverlay;
import java.util.*;
final class SubtitleSplitter {
 static final class Cue {
  final long start,end,speechStart,speechEnd;final String text;
  Cue(long s,long e,String t){this(s,e,s,e,t);}
  Cue(long s,long e,long ss,long se,String t){start=s;end=e;speechStart=ss;speechEnd=se;text=t;}
 }
 // The whole utterance as one cue, with the reason: no_boundary means that every place to split was protected.
 static final class Whole extends ArrayList<Cue>{final String reason;Whole(Cue c,String r){add(c);reason=r;}}
 private static List<Cue> whole(long start,long end,String text,String reason){return new Whole(new Cue(start,end,text),reason);}
 static String norm(String s){return s.replace('▁',' ').replaceAll("\\s+","");}
 static boolean boundary(int c){return "。！？!?．.".indexOf(c)>=0;}
 // Uncertain speaker changes must not cut a katakana word such as サイコパス.
 static boolean katakana(char c){return c>='ァ'&&c<='ヺ'||c=='ー';}
 static boolean insideKatakana(String s,int pos){return pos>0&&pos<s.length()&&katakana(s.charAt(pos-1))&&katakana(s.charAt(pos));}
 // Compounds such as 鍛冶職人 stay whole unless there is a clear pause between the characters.
 static boolean han(char c){return c=='々'||Character.UnicodeScript.of(c)==Character.UnicodeScript.HAN;}
 static boolean insideHan(String s,int pos){return pos>0&&pos<s.length()&&han(s.charAt(pos-1))&&han(s.charAt(pos));}
 // 正しく, 返して, 夜に: endings and particles stay with their kanji. <unk> stands for a kanji unknown to the model.
 // Words that open a sentence are let through; only ones that are no ending or particle (進まず, 夜だから).
 private static final String[] OPENERS={"まずは","かなり","しかし","そして","やっと","ようやく","きっと","ちょっと","それ","これ","この","その","あの","じゃあ","なぜ","どうして"};
 static boolean opener(String s,int pos){for(String o:OPENERS)if(s.startsWith(o,pos))return true;return false;}
 static boolean insideWord(String s,int pos){return pos>0&&pos<s.length()&&!opener(s,pos)&&((han(s.charAt(pos-1))||s.charAt(pos-1)=='>')&&Character.UnicodeScript.of(s.charAt(pos))==Character.UnicodeScript.HIRAGANA||han(s.charAt(pos-1))&&s.charAt(pos)=='<');}
 // Small kana, ん and the long vowel mark never start a word.
 static boolean cannotStart(char c){return "ぁぃぅぇぉっゃゅょゎんァィゥェォッャュョヮンー々".indexOf(c)>=0;}
 // Korean and English words end at a space; tokens do not. Numbers stay with their unit (40만).
 static boolean spaced(char c){return c>='가'&&c<='힣'||c<128&&Character.isLetterOrDigit(c);}
 static boolean real(String s){return s.codePoints().anyMatch(Character::isLetterOrDigit);}
 static List<Cue> split(String text,String[] tokens,float[] times,long start,long end,boolean valid){return split(text,tokens,times,start,end,valid,null);}
 static List<Cue> split(String text,String[] tokens,float[] times,long start,long end,boolean valid,float[] pcm){return split(text,tokens,times,start,end,valid,pcm,null);}
 static List<Cue> split(String text,String[] tokens,float[] times,long start,long end,boolean valid,float[] pcm,int[] speakerByToken){
  if(!valid||tokens==null||times==null||tokens.length!=times.length||tokens.length==0||end<=start)return whole(start,end,text,"tokens");
  String normalized=norm(text);StringBuilder joined=new StringBuilder();ArrayList<Integer> positions=new ArrayList<>();ArrayList<Long> frames=new ArrayList<>();ArrayList<Integer> speakers=new ArrayList<>();
  float prev=-1;
  for(int i=0;i<tokens.length;i++){
   if(tokens[i]==null||!Float.isFinite(times[i])||times[i]<0||times[i]<prev||times[i]>(end-start)/16000.0+.1)return whole(start,end,text,"times");prev=times[i];
   String token=norm(tokens[i]);if(real(token)){positions.add(joined.length());speakers.add(speakerByToken==null?-1:speakerByToken[i]);frames.add(Math.min(end-1,start+Math.round(times[i]*16000.0)));}joined.append(token);
  }
  if(!normalized.equals(joined.toString())||positions.isEmpty())return whole(start,end,text,"text");
  int[] map=new int[normalized.length()+1];int k=0;for(int i=0;i<text.length();i++){if(Character.isWhitespace(text.charAt(i))||text.charAt(i)=='▁')continue;if(k>=normalized.length())return whole(start,end,text,"text");map[k++]=i;}if(k!=normalized.length())return whole(start,end,text,"text");map[k]=text.length();
  int n=positions.size();if(n>1500)return whole(start,end,text,"long");
  positions.set(0,0);positions.add(normalized.length());
  // Quiet energy is evidence only; token onset gaps alone are not silence.
  double[] quiet=new double[n];if(pcm!=null&&pcm.length>0){
   double sum=0;for(float x:pcm)sum+=x*x;double threshold=Math.max(.0015,Math.sqrt(sum/pcm.length)*.12);
   for(int i=1;i<n;i++){int lo=(int)Math.max(0,frames.get(i-1)-start),hi=(int)Math.min(pcm.length,frames.get(i)-start);int run=0,best=0;
    for(int f=lo;f+320<=hi;f+=320){double energy=0;for(int j=f;j<f+320;j++)energy+=pcm[j]*pcm[j];if(Math.sqrt(energy/320)<threshold){run+=320;best=Math.max(best,run);}else run=0;}quiet[i]=best/16000.0;}
  }
  double[] cost=new double[n+1];Arrays.fill(cost,Double.POSITIVE_INFINITY);cost[0]=0;int[] back=new int[n+1];
  for(int j=1;j<=n;j++)for(int i=j-1;i>=0;i--){
   int from=positions.get(i),to=positions.get(j);int len=normalized.codePointCount(from,to);
   long ss=frames.get(i),se=Math.min(end,frames.get(j-1)+4800);double dur=Math.max(.06,(se-ss)/16000.0);
   if(i<j-1&&dur>10)break;
   int tail=normalized.codePointBefore(to);boolean terminal=boundary(tail);
   double v=.65+Math.pow(Math.max(0,1.4-dur),2)*2.5+Math.pow(Math.max(0,dur-4.0),2)*.85+Math.pow(Math.max(0,len-42)/12.0,2);
   if(j<n&&map[to]==map[to-1]+1&&spaced(normalized.charAt(to-1))&&spaced(normalized.charAt(to)))continue;
   if(j<n&&(JapaneseNumbers.protectedBoundary(normalized,to)||insideKatakana(normalized,to)||cannotStart(normalized.charAt(to))||(insideHan(normalized,to)||insideWord(normalized,to))&&quiet[j]<.25))continue;
   // A complete short response can be displayed longer than its speech duration.
   if(terminal){double available=((j<n?frames.get(j):end)-ss)/16000.0;double readable=Math.min(1.4,Math.max(dur,available));v-=Math.pow(Math.max(0,1.4-dur),2)*2.5;v+=Math.pow(Math.max(0,1.4-readable),2)*2.5;}
   if(j<n){v+=terminal? -1.25:1.8;if("のを".indexOf(normalized.charAt(to))>=0)v+=1.8;if(speakers.get(j-1)>=0&&speakers.get(j)>=0&&!speakers.get(j-1).equals(speakers.get(j)))v-=3.0;if("、，,".indexOf(tail)>=0)v-=.8;if("はがをにのとへで".indexOf(tail)>=0)v+=1.8;v-=Math.min(2.0,quiet[j]*5);}
   if(len<=4&&!terminal&&n>j-i)v+=3.0;
   // Do not merge independent terminal sentences simply to hit duration targets.
   for(int m=i+1;m<j;m++){int pos=positions.get(m);if(boundary(normalized.codePointBefore(pos))&&frames.get(m)-frames.get(i)>=8000&&frames.get(m)>frames.get(m-1))v+=2.5;}
   for(int m=i+1;m<j;m++)if(speakers.get(m-1)>=0&&speakers.get(m)>=0&&!speakers.get(m-1).equals(speakers.get(m)))v+=3.0;
   if(cost[i]+v<cost[j]){cost[j]=cost[i]+v;back[j]=i;}
  }
  if(!Double.isFinite(cost[n]))return whole(start,end,text,"no_boundary");
  ArrayList<int[]> spans=new ArrayList<>();for(int j=n;j>0;){int i=back[j];spans.add(new int[]{i,j});j=i;}Collections.reverse(spans);
  ArrayList<Cue> cues=new ArrayList<>();long last=start;StringBuilder check=new StringBuilder();
  for(int z=0;z<spans.size();z++){int i=spans.get(z)[0],j=spans.get(z)[1];long ss=frames.get(i),limit=j<n?frames.get(j):end;
   long se=Math.min(limit,Math.min(end,frames.get(j-1)+4800));if(se<=ss)return whole(start,end,text,"cues");
   long ds=Math.max(last,Math.max(start,ss-1600));long next=z+1<spans.size()?Math.max(ds,frames.get(spans.get(z+1)[0])-1600):end;
   String part=text.substring(map[positions.get(i)],map[positions.get(j)]).trim();if(!real(part))return whole(start,end,text,"cues");
   long desired=Math.max(16000,Math.min(64000,part.codePointCount(0,part.length())*1600L));
   long de=Math.min(next,Math.min(end,Math.max(se,ds+desired)));if(de<=ds)return whole(start,end,text,"cues");
   cues.add(new Cue(ds,de,ss,se,part));last=de;check.append(norm(part));
  }
  return check.toString().equals(normalized)?cues:whole(start,end,text,"text");
 }
}
