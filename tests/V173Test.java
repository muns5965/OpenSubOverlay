package dev.muns.opensuboverlay;
import java.util.*;
public final class V173Test {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static void fix(String a,String b){List<String> r=new ArrayList<>();String x=KoreanFix.apply(a,r);check(x.equals(b)&&r.isEmpty()==a.equals(b),a+" -> "+x+" "+r);}
 static void keep(String... all){for(String a:all)fix(a,a);}
 // No cue may start or end inside a word, and no character may be lost.
 static void words(String text,String[] tok,float[] at,int end){List<SubtitleSplitter.Cue> c=SubtitleSplitter.split(text,tok,at,0,end,true);check(c.size()>1,"splits "+text);String rest=text;StringBuilder all=new StringBuilder();
  for(SubtitleSplitter.Cue q:c){rest=rest.trim();check(rest.startsWith(q.text),"order "+q.text);rest=rest.substring(q.text.length());check(rest.isEmpty()||Character.isWhitespace(rest.charAt(0)),"inside a word: "+q.text+"|"+rest);all.append(SubtitleSplitter.norm(q.text));}check(all.toString().equals(SubtitleSplitter.norm(text)),"complete");}
 public static void main(String[] a){
  // Languages: the stored number keeps its meaning, every language is offered once.
  Set<Integer> seen=new HashSet<>();for(int i=0;i<5;i++){check(SpeechChoice.position(SpeechChoice.ORDER[i])==i,"order");seen.add(SpeechChoice.ORDER[i]);}check(seen.size()==5&&SpeechChoice.labels()[0].equals("한국어")&&SpeechChoice.CODES[0].equals("ja")&&SpeechChoice.CODES[3].equals("ko")&&SpeechChoice.position(99)==SpeechChoice.position(0),"stored numbers");
  // Japanese with NVIDIA, then Korean, then Japanese again.
  check(SpeechChoice.modelPosition("ja",1)==1&&SpeechChoice.models("ko").length==1&&SpeechChoice.modelPosition("ko",1)==0&&SpeechChoice.modelPosition("ja",1)==1&&SpeechChoice.modelPosition("ja",7)==0,"model memory");
  check(SpeechChoice.numbers("ja")&&SpeechChoice.numbers("auto")&&!SpeechChoice.numbers("ko"),"numbers");
  // Corrections and, more important, normal Korean that must stay.
  fix("선수한테테는 더","선수한테는 더");fix("우리 직원들들 잠도","우리 직원들 잠도");fix("해내는는 편이거든요.","해내는 편이거든요.");fix("전부 사들이기로로 했습니다.","전부 사들이기로 했습니다.");fix("본격화화된 가운데","본격화된 가운데");fix("의무화 되되면서","의무화 되면서");fix("해외 기업으로으로부터","해외 기업으로부터");fix("후에회 안 하게","후회 안 하게");fix("나오는 는 한류","나오는 한류");
  keep("공장장의 말","사이 이탈리아","항공사들이 이탈리아","들들 볶다","아들들이 왔다","큰아들들은","영화화된 소설","만화화","정말 정말","네네","좋은 은 목걸이","그들은 은 목걸이를","갈림길 기로로","점심 후에 회의","오후에회의","느는 는개비","한테 테니스","테테","허용되되 제한된다","");
  // Real device output that was cut as 의무|화 and 합|작.
  words("내년부터  국제선 항공류의 친환경 연료 혼합 이 의무화 되 되면서 국내 1조원 규 모의 시 장이 형성 될 전망 입니다.",new String[]{"내","년부터"," "," 국제","선"," 항공","류","의"," 친","환경"," 연","료"," 혼","합"," 이"," 의무","화"," 되"," ","되면서"," 국내"," ","1","조","원"," ","규"," 모","의"," 시"," 장","이"," 형성"," 될"," 전망"," 입니다","."},new float[]{0.54f,0.66f,0.78f,1.26f,1.68f,2.10f,2.52f,2.70f,3.00f,3.24f,3.72f,3.90f,4.14f,4.32f,4.44f,4.74f,5.10f,5.22f,5.34f,5.46f,5.88f,6.36f,6.48f,6.72f,6.84f,6.96f,7.08f,7.20f,7.26f,7.44f,7.68f,7.80f,8.04f,8.34f,8.58f,8.94f,9.06f},147552);
  words("그 사이 이탈리아 기업이 엘지화과 국내에 짓고 있는 합작 공장장의 친환경 항공률을.",new String[]{"그"," 사이"," 이탈리아"," 기업","이"," ","엘","지","화","과"," 국내","에"," 짓","고"," 있는"," 합","작"," 공장","장","의"," 친","환경"," 항공","률","을","."},new float[]{0.24f,0.42f,0.84f,1.20f,1.44f,1.62f,1.74f,1.92f,2.16f,2.34f,2.64f,2.88f,3.06f,3.18f,3.36f,3.78f,3.96f,4.26f,4.50f,4.62f,4.98f,5.22f,5.58f,5.88f,6.00f,6.18f},100448);
  words("This is an extraordinary example of recognition and it keeps going without any stop",new String[]{"This"," is"," an"," extra","ordin","ary"," example"," of"," recog","ni","tion"," and"," it"," keeps"," going"," without"," any"," stop"},new float[]{0,.4f,.7f,1.1f,1.6f,2.0f,2.6f,3.1f,3.5f,4.0f,4.4f,5.0f,5.5f,5.9f,6.4f,7.0f,7.6f,8.1f},16000*9);
  // Run line shows language and engine.
  RunState r=new RunState(RunState.Phase.RUNNING,false,1000,0,0,"","","한국어 · SenseVoice");check(r.line().equals("한국어 · SenseVoice · 음성 인식 중")&&r.detail().equals("음성 인식 중"),r.line());check(RunState.idle().line().isEmpty(),"idle");check(new RunState(RunState.Phase.ENDED,true,1,1,0,"wav_eof","","일본어 · NVIDIA Parakeet").line().equals("일본어 · NVIDIA Parakeet"),"ended");
  // Shown means drawn.
  CaptionTiming t=new CaptionTiming();check(!t.pending(),"none");t.shown(1,1,"a",false,0,0,0,false,false,"retry");check(t.pending()&&t.retries()==0,"not yet drawn");t.shown(2,1,"b",false,0,0,0,false,false,"extension");check(t.retries()==0&&t.undrawn()==1,"replaced before the draw");t.drawn(2,10);check(t.extensions()==1&&t.retries()==0&&!t.pending(),"drawn");
  t.shown(3,1,"b",true,0,0,0,false,false,"final");t.drawn(3,20);check(!t.pending()&&t.decided.count()==1,"unchanged text also completes");
  System.out.println("V173Test passed");
 }
}
