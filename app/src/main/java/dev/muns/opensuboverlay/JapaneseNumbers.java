package dev.muns.opensuboverlay;
import java.math.BigInteger;
import java.util.regex.*;
final class JapaneseNumbers {
 static final String DIG="〇零一二三四五六七八九", K="〇零一二三四五六七八九十百千万億兆";
 static final String N="[0-9０-９"+K+"]+";
 static final String UNIT="パーセント|％|%|秒間|分間|時間|年間|年|ヶ月|か月|月間|日間|秒|分|時|個|本|枚|人|円|倍|度|回|歳|才|階|点|件|台|レベル|キロメートル|メートル|キログラム|グラム";
 static final Pattern P=Pattern.compile("(?<![0-9０-９"+K+"])(マイナス)?("+N+")(?:点("+N+"))?\\s*("+UNIT+")(?![ァ-ヶーa-zA-Z])");
 static int digit(char c){if(c>='0'&&c<='9')return c-'0';if(c>='０'&&c<='９')return c-'０';int i=DIG.indexOf(c);return i<=0?i:i-1;}
 static String parse(String s){
  BigInteger total=BigInteger.ZERO,section=BigInteger.ZERO,number=BigInteger.ZERO;boolean pending=false;int lastSmall=10000;long lastLarge=Long.MAX_VALUE;
  for(char c:s.toCharArray()){int x=digit(c);if(x>=0){number=number.multiply(BigInteger.TEN).add(BigInteger.valueOf(x));pending=true;continue;}
   int small=c=='十'?10:c=='百'?100:c=='千'?1000:0;
   if(small>0){if(small>=lastSmall||(pending&&(number.signum()==0||number.compareTo(BigInteger.TEN)>=0)))return null;section=section.add((pending?number:BigInteger.ONE).multiply(BigInteger.valueOf(small)));number=BigInteger.ZERO;pending=false;lastSmall=small;continue;}
   long large=c=='万'?10000L:c=='億'?100000000L:c=='兆'?1000000000000L:0;
   if(large==0||large>=lastLarge)return null;BigInteger part=section.add(number);if(part.signum()==0)return null;total=total.add(part.multiply(BigInteger.valueOf(large)));section=number=BigInteger.ZERO;pending=false;lastSmall=10000;lastLarge=large;
  }return total.add(section).add(number).toString();
 }
 static String normalize(String text){Matcher m=P.matcher(text);StringBuffer out=new StringBuffer();while(m.find()){
   String left=m.group(2),fraction=m.group(3),unit=m.group(4);String replacement=m.group();
   // Do not rewrite ordinary compounds such as 一人前, 十分, 一度も or 一般 expressions.
   boolean ambiguous=unit.equals("人")||unit.equals("分")||unit.equals("度")||unit.equals("時")||unit.equals("点");
   boolean protectedWord=(unit.equals("人")&&(left.equals("一")||left.equals("二")))||(unit.equals("分")&&left.equals("十"))||(unit.equals("度")&&left.equals("一"))||(unit.equals("時")&&left.equals("一"));
   String value=parse(left);StringBuilder f=new StringBuilder();if(fraction!=null)for(char ch:fraction.toCharArray()){int x=digit(ch);if(x<0){value=null;break;}f.append(x);}
   if(value!=null&&!protectedWord&&(!ambiguous||left.length()>1||fraction!=null||m.group(1)!=null)){
    if(unit.equals("パーセント")||unit.equals("％"))unit="%";
    replacement=(m.group(1)==null?"":"-")+value+(fraction==null?"":"."+f)+unit;
   }
   m.appendReplacement(out,Matcher.quoteReplacement(replacement));
  }m.appendTail(out);return out.toString();}
 static boolean numeric(char c){return digit(c)>=0||K.indexOf(c)>=0;}
 static boolean protectedBoundary(String s,int pos){
  if(pos<=0||pos>=s.length())return false;
  if(numeric(s.charAt(pos-1))&&numeric(s.charAt(pos)))return true;
  Matcher m=P.matcher(s);while(m.find())if(m.start()<pos&&pos<m.end())return true;return false;
 }
}
