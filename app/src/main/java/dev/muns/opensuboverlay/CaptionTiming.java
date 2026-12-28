package dev.muns.opensuboverlay;
// Main-thread owned. Latency as seen on the screen, measured at the draw. After a quiet split the
// cut lies in the past, so its values are kept out of the speech-based numbers.
final class CaptionTiming {
 static final long HELD=700;
 // first: speech start to caption. end: speech end to final. decided: end-of-speech decision to final, all utterances.
 // gap: time between two different texts of one utterance. readable: how long the last text of an utterance stayed.
 final LatencyStats first=new LatencyStats(),end=new LatencyStats(),decided=new LatencyStats(),gap=new LatencyStats(),readable=new LatencyStats();
 private long seq=-1,id,speechMs,endMs,decidedMs,firstId=-1,lastId=-1,lastAt,drawnSeq=-1;private String text="",lastText="";private boolean terminal,carried,quiet;private int undrawn;
 void shown(long seq,long id,String text,boolean terminal,long speechMs,long endMs,long decidedMs,boolean carried,boolean quiet){
  if(this.seq>=0&&drawnSeq!=this.seq)undrawn++;
  this.seq=seq;this.id=id;this.text=text;this.terminal=terminal;this.speechMs=speechMs;this.endMs=endMs;this.decidedMs=decidedMs;this.carried=carried;this.quiet=quiet;
 }
 int undrawn(){return undrawn;}
 void drawn(long seq,long at){
  if(seq!=this.seq||drawnSeq==seq)return;drawnSeq=seq;
  if(firstId!=id){firstId=id;if(!carried)first.add(at-speechMs);}
  if(terminal){decided.add(at-decidedMs);if(!quiet)end.add(at-endMs);}
  if(lastId==id&&lastText.equals(text))return;
  if(lastId==id)gap.add(at-lastAt);else if(lastId>=0)readable.add(at-lastAt);
  lastId=id;lastText=text;lastAt=at;
 }
 void hidden(long at){if(lastId>=0)readable.add(at-lastAt);lastId=-1;lastText="";}
 // Rest of the minimum time for a caption whose final was empty or filtered; 0 = hide now. A new caption never waits for it.
 static long keep(long age){return Math.max(0,HELD-age);}
}
