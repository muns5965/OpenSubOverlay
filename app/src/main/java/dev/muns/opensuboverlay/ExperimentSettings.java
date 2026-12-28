package dev.muns.opensuboverlay;
import java.util.*;
// Presets and the one-time upgrade. Pure data so that it can be tested without Android.
// FIR is never part of a preset; only restoring the backup changes it.
final class ExperimentSettings {
 static final int VERSION=161;
 static final String VERSION_KEY="settingsVersion",BACKUP="backup161_",NOTICE="settingsNotice";
 static Map<String,Object> compatible(){Map<String,Object> m=new LinkedHashMap<>();m.put("vadThreshold",40);m.put("vadSilenceMs",350);m.put("maxSpeechS",10);m.put("prerollMs",0);m.put("firstMs",800);m.put("intervalMs",500);m.put("threads",4);m.put("optimizePartial",false);m.put("quietSplit",false);m.put("pausePartial",false);m.put("nativeTrace",false);m.put("thermalAdapt",false);m.put("extendPartial",false);return m;}
 static Map<String,Object> recommended(){Map<String,Object> m=compatible();m.put("prerollMs",300);m.put("firstMs",400);m.put("optimizePartial",true);m.put("quietSplit",true);m.put("thermalAdapt",true);return m;}
 // Values to write on the first start of this version; empty afterwards.
 static Map<String,Object> upgrade(Map<String,?> current){
  Map<String,Object> out=new LinkedHashMap<>();Object v=current.get(VERSION_KEY);if(v instanceof Integer&&(Integer)v>=VERSION)return out;
  out.put(VERSION_KEY,VERSION);if(current.isEmpty())return out;
  Map<String,Object> before=compatible();before.put("fir",false);
  for(Map.Entry<String,Object> e:before.entrySet()){Object x=current.get(e.getKey());if(x!=null&&x.getClass()==e.getValue().getClass())e.setValue(x);out.put(BACKUP+e.getKey(),e.getValue());}
  // An untouched old default and a deliberate choice of the same value look alike; hence backup and notice.
  List<String> changed=new ArrayList<>();
  if(before.get("prerollMs").equals(0)){out.put("prerollMs",300);changed.add("앞 여유 0→300ms");}
  if(before.get("firstMs").equals(800)){out.put("firstMs",400);changed.add("첫 인식 800→400ms");}
  out.put("optimizePartial",true);changed.add("중간 인식 최적화 켬");
  out.put(NOTICE,"업데이트로 바뀐 설정: "+String.join(", ",changed)+"\n원래대로 되돌리려면 '업데이트 이전 설정 복원'을 누르세요.");
  return out;
 }
 static Map<String,Object> backup(Map<String,?> current){Map<String,Object> m=new LinkedHashMap<>();for(Map.Entry<String,?> e:current.entrySet())if(e.getKey().startsWith(BACKUP))m.put(e.getKey().substring(BACKUP.length()),e.getValue());return m;}
}
