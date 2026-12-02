package dev.muns.opensuboverlay;
import android.app.*;import android.os.*;import android.content.*;import android.content.pm.PackageManager;import android.media.projection.MediaProjectionManager;import android.net.Uri;import android.provider.Settings;import android.view.*;import android.widget.*;
public class MainActivity extends Activity {
 private final Handler h=new Handler(Looper.getMainLooper()); private TextView status,overlay; private boolean ja=true,ko=true; private WindowManager wm;
 private final Runnable refresh=new Runnable(){public void run(){status.setText(ProbeService.status);h.postDelayed(this,500);}};
 public void onCreate(Bundle b){super.onCreate(b);wm=getSystemService(WindowManager.class);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,24,24,24);setContentView(l);
 TextView title=new TextView(this);title.setText("OpenSubOverlay 0.0.1 — 기술 검증");title.setTextSize(22);l.addView(title);
 button(l,"오버레이 권한 설정",()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
 button(l,"예제 자막 표시",()->showOverlay());button(l,"자막 숨기기",()->hideOverlay());
 Switch a=new Switch(this);a.setText("일본어 원문");a.setChecked(true);a.setOnCheckedChangeListener((v,c)->{ja=c;updateOverlay();});l.addView(a);
 Switch k=new Switch(this);k.setText("한국어 번역");k.setChecked(true);k.setOnCheckedChangeListener((v,c)->{ko=c;updateOverlay();});l.addView(k);
 button(l,"내부 음성 캡처 시작",()->{if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},4);return;}startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),5);});
 button(l,"음성 캡처 종료",()->stopService(new Intent(this,ProbeService.class)));
 status=new TextView(this);l.addView(status);h.post(refresh);}
 private void button(LinearLayout l,String t,Runnable r){Button b=new Button(this);b.setText(t);b.setOnClickListener(v->r.run());l.addView(b);}
 private void showOverlay(){if(!Settings.canDrawOverlays(this)){Toast.makeText(this,"오버레이 권한 필요",0).show();return;}if(overlay!=null)return;overlay=new TextView(this);overlay.setTextSize(22);overlay.setTextColor(-1);overlay.setBackgroundColor(0xb0000000);overlay.setGravity(Gravity.CENTER);overlay.setPadding(12,8,12,8);
 WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,android.graphics.PixelFormat.TRANSLUCENT);p.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;p.y=90;p.alpha=0.79f;
 try{wm.addView(overlay,p);updateOverlay();}catch(RuntimeException e){overlay=null;Toast.makeText(this,e.toString(),1).show();}}
 private void updateOverlay(){if(overlay!=null){overlay.setText((ja?"明日は何時に出発しますか？":"")+(ja&&ko?"\n":"")+(ko?"내일은 몇 시에 출발합니까?":""));overlay.setVisibility(ja||ko?View.VISIBLE:View.GONE);}}
 private void hideOverlay(){if(overlay!=null){wm.removeView(overlay);overlay=null;}}
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==5&&result==RESULT_OK&&data!=null){Intent i=new Intent(this,ProbeService.class);i.putExtra("result",result);i.putExtra("data",data);startForegroundService(i);}}
 @Override protected void onDestroy(){h.removeCallbacks(refresh);hideOverlay();super.onDestroy();}
}