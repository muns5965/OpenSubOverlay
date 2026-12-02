package dev.muns.opensuboverlay;
public final class SubtitleSplitterTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 public static void main(String[] args){
  var c=SubtitleSplitter.split("はい。いいえ。",new String[]{"はい","。","いいえ","。"},new float[]{0,.5f,2,2.5f},0,48000,true);
  check(c.size()==2,"sentence boundary");check(c.get(1).speechStart==32000,"token timing");check(c.get(0).end<=c.get(1).start,"overlap");
  check(c.get(0).text.equals("はい。"),"punctuation");check(c.get(1).text.equals("いいえ。"),"punctuation");
  var q=SubtitleSplitter.split("俺は大魔法ブラハム。",new String[]{"俺","は","大","魔","法","ブ","ラ","ハ","ム","。"},new float[]{0,.3f,1.14f,1.32f,1.56f,2.1f,2.22f,2.4f,2.58f,3.06f},0,50400,true);
  check(q.size()==1,"short phrase fragmentation");
  var r=SubtitleSplitter.split("ほ！",new String[]{"ほ","！"},new float[]{1.26f,2.46f},0,41376,true);
  check(r.size()==1&&r.get(0).speechStart==20160&&r.get(0).start==18560,"leading silence correction");
  check(SubtitleSplitter.split("異なる",new String[]{"はい","。"},new float[]{0,.5f},0,16000,true).size()==1,"mismatch fallback");
  var digits=SubtitleSplitter.split("黒金33個。",new String[]{"黒","金","3","3","個","。"},new float[]{0,.2f,1,5,5.2f,5.4f},0,96000,true);
  for(var cue:digits)check(!cue.text.endsWith("3"),"numeric boundary");
  System.out.println("SubtitleSplitter tests passed");
 }
}
