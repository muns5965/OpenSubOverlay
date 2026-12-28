package dev.muns.opensuboverlay;
// Display and SRT only; diagnostics always keep the unfiltered text. The Parakeet CTC model
// writes a lone うん for noise and music, so the weak level removes nothing else.
final class CaptionFilter {
 static final int OFF=0,WEAK=1,STRONG=2;
 // The model writes this for a character it does not have. Splitting needs it, since tokens and text must match,
 // so it goes only when a finished cue or caption is shown.
 static final String UNKNOWN="<unk>";
 static String visible(String text){return text.contains(UNKNOWN)?text.replace(UNKNOWN,"").replaceAll(" {2,}"," ").trim():text;}
 static boolean hasText(String text){return visible(text).codePoints().anyMatch(Character::isLetterOrDigit);}
 static String apply(String text,int level){
  if(level==OFF||text.isEmpty())return text;
  StringBuilder b=new StringBuilder();visible(text).codePoints().filter(c->Character.isLetterOrDigit(c)).forEach(b::appendCodePoint);String core=b.toString();
  return core.equals("うん")||level==STRONG&&!core.isEmpty()&&core.replace("はい","").matches("[あうえんーっ]*")?"":text;
 }
}
