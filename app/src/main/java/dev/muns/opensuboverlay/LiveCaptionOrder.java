package dev.muns.opensuboverlay;
// Main-thread owned. Finals replace partials of the same utterance even when VAD trims their tail.
final class LiveCaptionOrder {
 private long id=-1,end=-1;private boolean finalized;
 boolean accept(long group,long frame,boolean terminal){
  if(group<id)return false;
  if(group>id){id=group;end=-1;finalized=false;}
  if(finalized||(!terminal&&frame<=end))return false;
  end=frame;finalized=terminal;return true;
 }
}
