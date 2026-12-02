package dev.muns.opensuboverlay;
public final class SubtitleSplitterTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  var c=SubtitleSplitter.split("はい。いいえ。",new String[]{"はい","。","いいえ","。"},new float[]{0,.5f,2,2.5f},0,48000,true);
  check(c.size()==2);check(c.get(1).start==32000);check(c.get(0).end<=c.get(1).start);
  check(c.get(0).text.equals("はい。"));check(c.get(1).text.equals("いいえ。"));
  var q=SubtitleSplitter.split("本当！？そうだ。",new String[]{"本当","！","？","そうだ","。"},new float[]{0,.5f,.6f,2,2.5f},0,48000,true);
  check(q.size()==2);check(q.get(0).text.equals("本当！？"));check(q.get(1).text.equals("そうだ。"));
  check(SubtitleSplitter.split("異なる",new String[]{"はい","。"},new float[]{0,.5f},0,16000,true).size()==1);
  check(SubtitleSplitter.split("はい。",new String[]{"はい","。"},new float[]{0,.5f},0,16000,false).size()==1);
  System.out.println("SubtitleSplitter tests passed");
 }
}
