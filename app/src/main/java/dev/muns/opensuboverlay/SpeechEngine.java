package dev.muns.opensuboverlay;
import com.k2fsa.sherpa.onnx.*;
import java.io.File;
final class SpeechEngine implements AutoCloseable {
 static final int SENSEVOICE=SpeechChoice.SENSEVOICE,PARAKEET=SpeechChoice.PARAKEET;
 final int kind;private final OfflineRecognizer recognizer;
 SpeechEngine(File dir,String lang,int threads){this(SENSEVOICE,dir,lang,threads);}
 SpeechEngine(int kind,File dir,String lang,int threads){
 this.kind=kind;OfflineRecognizerConfig cfg=new OfflineRecognizerConfig();
 OfflineModelConfig m=cfg.getModelConfig();String model=new File(dir,"model.int8.onnx").getAbsolutePath();
 m.setTokens(new File(dir,"tokens.txt").getAbsolutePath());m.setNumThreads(threads);m.setProvider("cpu");
 if(kind==PARAKEET)m.getNemo().setModel(model);
 else{m.setModelType("sense_voice");OfflineSenseVoiceModelConfig sv=m.getSenseVoice();sv.setModel(model);sv.setLanguage(lang);sv.setUseInverseTextNormalization(true);}
 recognizer=new OfflineRecognizer(null,cfg);
 }
 static String name(int kind){return kind==PARAKEET?"NVIDIA Parakeet":"SenseVoice";}
 static String id(int kind){return kind==PARAKEET?"parakeet-tdt_ctc-0.6b-ja-35000-int8":"sense-voice-2024-07-17-int8";}
 // Parakeet knows Japanese only.
 static boolean supports(int kind,String lang){return kind!=PARAKEET||"ja".equals(lang);}
 OfflineRecognizerResult decodeResult(float[] samples){OfflineStream s=recognizer.createStream();try{s.acceptWaveform(samples,16000);recognizer.decode(s);return recognizer.getResult(s);}finally{s.release();}}
 public void close(){recognizer.release();}
}
