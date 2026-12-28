package dev.muns.opensuboverlay;
import android.content.Context;
import com.k2fsa.sherpa.onnx.*;
import java.util.*;
final class SpeakerSplitter implements AutoCloseable {
 static final class Turn {final int start,end,speaker;Turn(int s,int e,int k){start=s;end=e;speaker=k;}}
 private final OfflineSpeakerDiarization engine;
 SpeakerSplitter(Context c){OfflineSpeakerDiarizationConfig config=new OfflineSpeakerDiarizationConfig();config.getSegmentation().getPyannote().setModel(SpeakerModels.segmentation(c).getAbsolutePath());config.getSegmentation().setNumThreads(2);config.setEmbedding(new SpeakerEmbeddingExtractorConfig(SpeakerModels.embedding(c).getAbsolutePath(),2,false,"cpu"));config.getClustering().setThreshold(.5f);config.setMinDurationOn(.15f);config.setMinDurationOff(.15f);engine=new OfflineSpeakerDiarization(null,config);}
 List<Turn> split(float[] audio){List<Turn> result=new ArrayList<>();if(audio.length<16000*2){result.add(new Turn(0,audio.length,-1));return result;}
 List<int[]> segments=null;int covered=0;
 for(int offset:SpeakerWindows.starts(audio.length)){int end=Math.min(audio.length,offset+SpeakerWindows.WINDOW);List<int[]> part=window(offset==0&&end==audio.length?audio:Arrays.copyOfRange(audio,offset,end));segments=segments==null?part:SpeakerWindows.join(segments,covered,part,offset);covered=end;}
 int cursor=0;for(int[] segment:segments){int start=segment[0],end=segment[1];if(end<=cursor)continue;
 // Preserve unassigned audio, and never decode the same overlapping samples twice.
 if(start>cursor)result.add(new Turn(cursor,start,-1));start=Math.max(cursor,start);if(end>start){result.add(new Turn(start,end,segment[2]));cursor=end;}}
 if(cursor<audio.length)result.add(new Turn(cursor,audio.length,-1));
 // Very short uncovered spans are attached to a neighboring turn, not discarded.
 for(int i=0;i<result.size();){Turn t=result.get(i);if(t.speaker==-1&&t.end-t.start<3200&&result.size()>1){if(i>0){Turn prev=result.get(i-1);result.set(i-1,new Turn(prev.start,t.end,prev.speaker));result.remove(i);}else{Turn next=result.get(1);result.set(1,new Turn(t.start,next.end,next.speaker));result.remove(0);}}else i++;}
 return result;}
 // audio must not exceed SpeakerWindows.WINDOW, see the note there.
 private List<int[]> window(float[] audio){OfflineSpeakerDiarizationSegment[] found=engine.process(audio);Arrays.sort(found,Comparator.comparingDouble(OfflineSpeakerDiarizationSegment::getStart));List<int[]> r=new ArrayList<>();for(OfflineSpeakerDiarizationSegment s:found){int start=Math.max(0,Math.min(audio.length,Math.round(s.getStart()*16000))),end=Math.max(0,Math.min(audio.length,Math.round(s.getEnd()*16000)));if(end>start)r.add(new int[]{start,end,s.getSpeaker()});}return r;}
 public void close(){engine.release();}
}
