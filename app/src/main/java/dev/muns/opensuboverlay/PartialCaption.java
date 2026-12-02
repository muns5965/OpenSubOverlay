package dev.muns.opensuboverlay;
final class PartialCaption {
 private PartialCaption(){}
 // Display only: keep actual questions/exclamations, omit speculative final periods.
 static String text(String s){int end=s.length();while(end>0){char c=s.charAt(end-1);if(c=='。'||c=='．'||c=='.'||Character.isWhitespace(c))end--;else break;}return s.substring(0,end);}
 // Unchanged text must not restart the hide timer, even if repeatedly decoded.
 static boolean refresh(long oldId,String oldText,boolean oldTerminal,long id,String text,boolean terminal){
  return oldId!=id||!oldText.equals(text)||(terminal&&!oldTerminal);
 }
 static long holdMs(String text){return Math.max(3000,Math.min(6500,text.codePointCount(0,text.length())*100L));}
}
