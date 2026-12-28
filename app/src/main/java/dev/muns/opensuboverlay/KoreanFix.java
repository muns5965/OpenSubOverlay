package dev.muns.opensuboverlay;
import java.util.*;
import java.util.regex.*;
// Doubled endings written by the recognizer. Applied to finished cues and to the overlay, never before
// splitting: the splitter needs text equal to the tokens. Doubled syllables are also normal Korean
// (공장장, 아들들, 영화화, 들들 볶다, 그들은 은 목걸이를), so there is no general rule, only endings that cannot be right.
final class KoreanFix {
 private static final String W="(?<![가-힣])",E="(?![가-힣])";
 private static final Object[][] RULES={
  {"들들",Pattern.compile("(?<=[가-힣][가-힣&&[^아]])들들(?=(?:은|이|을|의|도|만|과|에게|한테|에게는|한테는)?"+E+")"),"들"},
  {"한테테",Pattern.compile("(?<=[가-힣])한테테(?=(?:는|도|만|서)?"+E+")"),"한테"},
  {"는는",Pattern.compile("(?<=[가-힣])는는"+E),"는"},
  {"는 는",Pattern.compile("(?<=[가-힣]는) 는"+E),""},
  {"를 를",Pattern.compile("(?<=[가-힣]를) 를"+E),""},
  {"기로로",Pattern.compile("(?<=[가-힣])기로로"+E),"기로"},
  {"으로으로",Pattern.compile("(?<=[가-힣])으로으로"),"으로"},
  {"되되",Pattern.compile("되되(?=면|었|는|어)"),"되"},
  {"화화",Pattern.compile("(?<=본격|의무|활성|현실|가속|장기|대중|상용|안정|최적|자동|일반|정상|구체|다양|전문)화화"),"화"},
  {"후에회",Pattern.compile(W+"후에회(?=(?:를|는|도)?"+E+")"),"후회"}};
 static String apply(String text,List<String> reasons){
  for(Object[] r:RULES){Matcher m=((Pattern)r[1]).matcher(text);if(!m.find())continue;text=m.replaceAll((String)r[2]);if(reasons!=null)reasons.add((String)r[0]);}
  return text;
 }
}
