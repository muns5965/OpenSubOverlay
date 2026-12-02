package dev.muns.opensuboverlay;
import android.content.Context;
import com.k2fsa.sherpa.onnx.*;
import java.util.*;
final class SpeakerSplitter implements AutoCloseable {
 static final class Turn {final int start,end,speaker;Turn(int s,int e,int k){start=s;end=e;speaker=k;}}
 private final OfflineSpeakerDiarization engine;
 SpeakerSplitter(Context c){OfflineSpeakerDiarizationConfig config=new OfflineSpeakerDiarizationConfig();config.getSegmentation().getPyannote().setModel(SpeakerModels.segmentation(c).getAbsolutePath());config.getSegmentation().setNumThreads(2);config.setEmbedding(new SpeakerEmbeddingExtractorConfig(SpeakerModels.embedding(c).getAbsolutePath(),2,false,"cpu"));config.getClustering().setThreshold(.5f);config.setMinDurationOn(.15f);config.setMinDurationOff(.15f);engine=new OfflineSpeakerDiarization(null,config);}
 List<Turn> split(float[] audio){List<Turn> result=new ArrayList<>();if(audio.length<16000*2){result.add(new Turn(0,audio.length,-1));return result;}
 OfflineSpeakerDiarizationSegment[] segments=engine.process(audio);Arrays.sort(segments,Comparator.comparingDouble(OfflineSpeakerDiarizationSegment::getStart));
 int cursor=0;for(OfflineSpeakerDiarizationSegment segment:segments){int start=Math.max(0,Math.min(audio.length,Math.round(segment.getStart()*16000))),end=Math.max(0,Math.min(audio.length,Math.round(segment.getEnd()*16000)));if(end<=cursor)continue;
 // Preserve unassigned audio, and never decode the same overlapping samples twice.
 if(start>cursor)result.add(new Turn(cursor,start,-1));start=Math.max(cursor,start);if(end>start){result.add(new Turn(start,end,segment.getSpeaker()));cursor=end;}}
 if(cursor<audio.length)result.add(new Turn(cursor,audio.length,-1));
 // Very short uncovered spans are attached to a neighboring turn, not discarded.
 for(int i=0;i<result.size();){Turn t=result.get(i);if(t.speaker==-1&&t.end-t.start<3200&&result.size()>1){if(i>0){Turn prev=result.get(i-1);result.set(i-1,new Turn(prev.start,t.end,prev.speaker));result.remove(i);}else{Turn next=result.get(1);result.set(1,new Turn(t.start,next.end,next.speaker));result.remove(0);}}else i++;}
 return result;}
 public void close(){engine.release();}
}
