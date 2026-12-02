package dev.muns.opensuboverlay;
// Provisional agreement only: final ASR is always authoritative. No text is lost in storage.
final class LiveAgreement {
 private long id=-1;private String previous="";
 int stablePrefix(long group,String text,boolean terminal){
  if(group!=id){id=group;previous="";}
  int n=0;
  if(terminal)n=text.length();
  else {int limit=Math.min(previous.length(),text.length());while(n<limit&&previous.charAt(n)==text.charAt(n))n++;if(n>0&&Character.isHighSurrogate(text.charAt(n-1)))n--;}
  previous=text;return n;
 }
}
