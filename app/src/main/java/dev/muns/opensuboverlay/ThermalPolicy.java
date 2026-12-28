package dev.muns.opensuboverlay;
// Longer gaps between provisional captions on a warm phone. The first caption, the early retry and finals never wait.
// These are lower bounds: the chosen interval and twice the last inference time still count.
// A rise applies at once. A fall needs HOLD_MS without going back up, then the warmest reading of that time applies.
final class ThermalPolicy {
 static final long HOLD_MS=60000;
 private static final int[] SHORT={0,600,800,1200},LONG={0,1000,1200,1500};
 private int level,warmest;private long since=-1;
 int level(){return level;}
 int shortMs(){return SHORT[level];}
 int longMs(){return LONG[level];}
 // status: PowerManager thermal status, negative when unknown. Returns true when the level changed.
 boolean update(int status,long now){
  if(status<0)return false;int s=Math.min(3,status);
  if(s>=level){since=-1;boolean up=s>level;level=s;return up;}
  if(since<0){since=now;warmest=s;return false;}
  warmest=Math.max(warmest,s);if(now-since<HOLD_MS)return false;
  level=warmest;if(s<level){since=now;warmest=s;}else since=-1;return true;
 }
}
