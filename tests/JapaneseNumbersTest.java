package dev.muns.opensuboverlay;
public final class JapaneseNumbersTest {
 static void eq(String a,String b){String c=JapaneseNumbers.normalize(a);if(!c.equals(b))throw new AssertionError(a+" => "+c+" expected "+b);}
 public static void main(String[] args){
  eq("理解度百パーセント","理解度100%");eq("三百年","300年");eq("五秒間","5秒間");eq("九十個、三十三個","90個、33個");eq("一万五千円","15000円");eq("三点五倍","3.5倍");eq("マイナス十度","-10度");eq("二千二十六年","2026年");
  eq("一緒に一生懸命、万が一、一般的、四天王、一石二鳥","一緒に一生懸命、万が一、一般的、四天王、一石二鳥");
  eq("十分、一人前、一度も","十分、一人前、一度も");eq("100%","100%");eq("三0百年","三0百年");eq("3百年","300年");eq("3万5000円","35000円");eq("三〇〇年","300年");eq("百十四レベル","114レベル");
  if(!JapaneseNumbers.protectedBoundary("黒金三十三個",4))throw new AssertionError("number split");
  if(SpeakerMatch.assign(0,100,new int[]{0,50},new int[]{50,100},new int[]{0,1})!=-1)throw new AssertionError("tie");
  if(SpeakerMatch.assign(0,100,new int[]{0,80},new int[]{80,100},new int[]{2,-1})!=2)throw new AssertionError("dominant");
  System.out.println("JapaneseNumbers and SpeakerMatch tests passed");
 }
}
