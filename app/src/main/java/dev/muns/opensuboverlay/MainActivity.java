package dev.muns.opensuboverlay;
import android.app.*;import android.os.*;import android.content.*;import android.content.pm.PackageManager;import android.media.projection.MediaProjectionManager;import android.net.Uri;import android.provider.Settings;import android.view.*;import android.widget.*;import java.io.*;
public class MainActivity extends Activity {
 private final Handler h=new Handler(Looper.getMainLooper());private TextView status,model,history,overlay;private boolean ja=true,ko=true,recognize;private WindowManager wm;private Switch stereo;private Spinner language;private ProgressBar modelProgress;private TextView modelStage;private Button downloadButton,deleteButton;
 private final Runnable refresh=new Runnable(){public void run(){status.setText(ProbeService.status+"\n"+ProbeService.diagnostics+"\n"+ProbeService.latest);model.setText((ModelStore.speechReady(MainActivity.this)?"모델 설치됨":"모델 미설치")+"\n"+ModelStore.status);refreshModel();history.setText(ProbeService.history);h.postDelayed(this,500);}};
 public void onCreate(Bundle b){super.onCreate(b);wm=getSystemService(WindowManager.class);ScrollView scroll=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,24,24,24);scroll.addView(l);setContentView(scroll);
 text(l,"OpenSubOverlay 0.0.4 — 음성인식 시험",22);
 button(l,"오버레이 권한 설정",()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
 button(l,"예제 자막 표시",this::showOverlay);button(l,"예제 자막 숨기기",this::hideOverlay);
 Switch a=new Switch(this);a.setText("원어 자막");a.setChecked(ProbeService.showOriginal);a.setOnCheckedChangeListener((v,c)->{ja=c;ProbeService.setOriginal(c);updateOverlay();});l.addView(a);
 Switch k=new Switch(this);k.setText("한국어 번역 (예제만)");k.setChecked(true);k.setOnCheckedChangeListener((v,c)->{ko=c;updateOverlay();});l.addView(k);
 stereo=new Switch(this);stereo.setText("48kHz Stereo 우선 (실패 시 Mono)");stereo.setChecked(true);l.addView(stereo);
 language=new Spinner(this);language.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"일본어","영어","자동","한국어","중국어"}));l.addView(language);
 model=text(l,"",16);modelStage=text(l,"다운로드 대기",16);
 modelProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);modelProgress.setMax(1000);modelProgress.setIndeterminate(false);l.addView(modelProgress,new LinearLayout.LayoutParams(-1,Math.round(12*getResources().getDisplayMetrics().density)));
 downloadButton=button(l,"음성인식 + VAD 모델 설치",()->ModelStore.download(this));deleteButton=button(l,"모델 삭제",()->ModelStore.delete(this));
 button(l,"내부 음성 캡처 시험",()->start(false));button(l,"실제 음성인식 시작",()->start(true));button(l,"캡처/인식 종료",()->stopService(new Intent(this,ProbeService.class)));button(l,"측정 통계 초기화",()->ProbeService.reset.incrementAndGet());button(l,"SRT 내보내기",this::exportSrt);status=text(l,"",16);history=text(l,"",16);h.post(refresh);}
 private TextView text(LinearLayout l,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);l.addView(t);return t;}
 private Button button(LinearLayout l,String t,Runnable r){Button b=new Button(this);b.setText(t);b.setOnClickListener(v->r.run());l.addView(b);return b;}
 private void refreshModel(){ModelStore.Progress p=ModelStore.snapshot(this);boolean busy=ModelStore.busy,ready=ModelStore.speechReady(this);
 if(modelProgress.isIndeterminate()!=p.indeterminate)modelProgress.setIndeterminate(p.indeterminate);
 double ratio=p.total>0?Math.max(0,Math.min(1,p.done/(double)p.total)):0;
 if(!p.indeterminate)modelProgress.setProgress((int)Math.round(ratio*1000));
 modelStage.setText(p.indeterminate?p.phase+" …":String.format(java.util.Locale.US,"%s · %.1f%% · %.1f / %.1f MB",p.phase,ratio*100,p.done/1000000.0,p.total/1000000.0));
 downloadButton.setEnabled(!busy&&!ready&&!ProbeService.active);deleteButton.setEnabled(!busy&&!ProbeService.active);
 downloadButton.setText(busy?"모델 처리 중":ready?"모델 설치 완료":"음성인식 + VAD 모델 설치");
 }
 private void start(boolean asr){if(ProbeService.active){Toast.makeText(this,"기존 캡처 종료 필요",0).show();return;}if(asr&&!ModelStore.speechReady(this)){Toast.makeText(this,"모델을 먼저 다운로드",0).show();return;}recognize=asr;hideOverlay();if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},4);return;}startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),5);}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==4&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)start(recognize);}
 private void showOverlay(){if(!Settings.canDrawOverlays(this)){Toast.makeText(this,"권한 필요",0).show();return;}if(overlay!=null)return;overlay=new TextView(this);overlay.setTextSize(22);overlay.setTextColor(-1);overlay.setBackgroundColor(0xb0000000);overlay.setGravity(Gravity.CENTER);overlay.setPadding(12,8,12,8);WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,android.graphics.PixelFormat.TRANSLUCENT);p.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;p.y=90;p.alpha=.79f;wm.addView(overlay,p);updateOverlay();}
 private void updateOverlay(){if(overlay!=null){overlay.setText((ja?"明日は何時に出発しますか？":"")+(ja&&ko?"\n":"")+(ko?"내일은 몇 시에 출발합니까?":""));overlay.setVisibility(ja||ko?View.VISIBLE:View.GONE);}}
 private void hideOverlay(){if(overlay!=null){wm.removeView(overlay);overlay=null;}}
 private void exportSrt(){if(ProbeService.active||ProbeService.saved.isEmpty()){Toast.makeText(this,"인식 종료 후 저장 파일 확인",0).show();return;}Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/x-subrip");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"capture.srt");startActivityForResult(i,6);}
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;if(req==5){Intent i=new Intent(this,ProbeService.class);i.putExtra("result",result);i.putExtra("data",data);i.putExtra("stereo",stereo.isChecked());i.putExtra("recognize",recognize);i.putExtra("lang",new String[]{"ja","en","auto","ko","zh"}[language.getSelectedItemPosition()]);startForegroundService(i);}else if(req==6){try(InputStream in=new FileInputStream(ProbeService.saved);OutputStream out=getContentResolver().openOutputStream(data.getData())){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);Toast.makeText(this,"SRT 저장 완료",0).show();}catch(Exception e){Toast.makeText(this,e.toString(),1).show();}}}
 @Override protected void onDestroy(){h.removeCallbacks(refresh);hideOverlay();super.onDestroy();}
}
