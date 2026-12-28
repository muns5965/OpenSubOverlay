package dev.muns.opensuboverlay;
// Display and SRT only; diagnostics always keep the unfiltered text. The Parakeet CTC model
// writes a lone うん for noise and music, so the weak level removes nothing else.
final class CaptionFilter {
 static final int OFF=0,WEAK=1,STRONG=2;
 static String apply(String text,int level){
  if(level==OFF||text.isEmpty())return text;
  StringBuilder b=new StringBuilder();text.codePoints().filter(c->Character.isLetterOrDigit(c)).forEach(b::appendCodePoint);String core=b.toString();
  return core.equals("うん")||level==STRONG&&!core.isEmpty()&&core.replace("はい","").matches("[あうえんーっ]*")?"":text;
 }
}
