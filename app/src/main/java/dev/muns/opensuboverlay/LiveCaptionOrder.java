package dev.muns.opensuboverlay;
// Main-thread display ordering. An old partial or final may never replace newer audio.
final class LiveCaptionOrder {
 private long newestEnd=-1,finalEnd=-1;
 boolean accept(long end,boolean terminal){
  if(terminal){finalEnd=Math.max(finalEnd,end);if(end<newestEnd)return false;}
  else if(end<=finalEnd||end<=newestEnd)return false;
  newestEnd=Math.max(newestEnd,end);return true;
 }
}
