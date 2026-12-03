package dev.muns.opensuboverlay;
import android.app.*;import android.content.Context;import android.os.Build;import java.util.*;
final class ExitReport {
 static String read(Context c){
  if(Build.VERSION.SDK_INT<30)return "Android 11 미만: 종료 사유 API 미지원";
  try{ActivityManager am=c.getSystemService(ActivityManager.class);List<ApplicationExitInfo> rows=am.getHistoricalProcessExitReasons(c.getPackageName(),0,10);StringBuilder b=new StringBuilder();
   for(ApplicationExitInfo x:rows){b.append(new java.util.Date(x.getTimestamp())).append(" | ").append(label(x.getReason())).append(" (").append(x.getReason()).append(") | status=").append(x.getStatus()).append(" | pid=").append(x.getPid()).append(" | PSS=").append(x.getPss()).append("KB RSS=").append(x.getRss()).append("KB\n").append(x.getDescription()).append("\n\n");}
   return b.length()==0?"시스템 종료 기록 없음":b.toString();
  }catch(Exception e){return "종료 기록 조회 실패: "+e;}
 }
 static java.io.File trace(Context c)throws java.io.IOException{
  if(Build.VERSION.SDK_INT<31)return null;ActivityManager am=c.getSystemService(ActivityManager.class);
  for(ApplicationExitInfo x:am.getHistoricalProcessExitReasons(c.getPackageName(),0,10)){if(x.getReason()!=ApplicationExitInfo.REASON_CRASH_NATIVE)continue;try(java.io.InputStream in=x.getTraceInputStream()){if(in==null)continue;java.io.File f=new java.io.File(c.getFilesDir(),"native-tombstone-"+x.getTimestamp()+".pb");try(java.io.OutputStream out=new java.io.FileOutputStream(f)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}return f;}}
  return null;
 }
 static String label(int r){switch(r){case 1:return "자체 종료";case 2:return "시그널 종료";case 3:return "메모리 부족";case 4:return "Java 충돌";case 5:return "네이티브 충돌";case 6:return "ANR";case 7:return "초기화 실패";case 8:return "권한 변경";case 9:return "과도한 자원 사용";case 10:return "사용자 요청";case 11:return "사용자 중지";case 12:return "의존 프로세스 종료";case 13:return "기타";case 14:return "프로세스 상태 동결";case 15:return "패키지 상태 변경";case 16:return "패키지 업데이트";default:return "알 수 없음";}}
}
