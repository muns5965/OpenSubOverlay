package dev.muns.opensuboverlay;
import com.k2fsa.sherpa.onnx.*;
import java.io.File;
final class SpeechEngine implements AutoCloseable {
 private final OfflineRecognizer recognizer;
 SpeechEngine(File dir,String lang,int threads){
 OfflineRecognizerConfig cfg=new OfflineRecognizerConfig();
 OfflineModelConfig m=cfg.getModelConfig();
 m.setTokens(new File(dir,"tokens.txt").getAbsolutePath());m.setNumThreads(threads);m.setProvider("cpu");m.setModelType("sense_voice");
 OfflineSenseVoiceModelConfig sv=m.getSenseVoice();sv.setModel(new File(dir,"model.int8.onnx").getAbsolutePath());sv.setLanguage(lang);sv.setUseInverseTextNormalization(true);
 recognizer=new OfflineRecognizer(null,cfg);
 }
 OfflineRecognizerResult decodeResult(float[] samples){OfflineStream s=recognizer.createStream();try{s.acceptWaveform(samples,16000);recognizer.decode(s);return recognizer.getResult(s);}finally{s.release();}}
 String decode(float[] samples){return decodeResult(samples).getText().trim();}
 public void close(){recognizer.release();}
}
