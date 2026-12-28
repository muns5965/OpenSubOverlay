package dev.muns.opensuboverlay;
// Language and model selection. The stored language number keeps its old meaning; only the order on screen differs.
final class SpeechChoice {
 static final int SENSEVOICE=0,PARAKEET=1;
 static final String[] CODES={"ja","en","auto","ko","zh"};
 private static final String[] NAMES={"일본어","영어","자동 감지","한국어","중국어"};
 static final int[] ORDER={3,0,1,4,2};
 static final String MODEL_KEY="asrModel_ja";
 static String name(String code){for(int i=0;i<CODES.length;i++)if(CODES[i].equals(code))return NAMES[i];return code;}
 static String[] labels(){String[] a=new String[ORDER.length];for(int i=0;i<a.length;i++)a[i]=NAMES[ORDER[i]];return a;}
 static int position(int stored){for(int i=0;i<ORDER.length;i++)if(ORDER[i]==stored)return i;return position(0);}
 // Only Japanese has a second model; its last choice survives a switch to another language and back.
 static int[] models(String code){return "ja".equals(code)?new int[]{SENSEVOICE,PARAKEET}:new int[]{SENSEVOICE};}
 static int modelPosition(String code,int remembered){int[] m=models(code);for(int i=0;i<m.length;i++)if(m[i]==remembered)return i;return 0;}
 static boolean numbers(String code){return "ja".equals(code)||"auto".equals(code);}
}
