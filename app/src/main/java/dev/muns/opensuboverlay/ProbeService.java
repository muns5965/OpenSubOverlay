package dev.muns.opensuboverlay;
import android.app.*;import android.content.*;import android.content.pm.ServiceInfo;import android.media.*;import android.media.projection.*;import android.os.*;
public class ProbeService extends Service {
 public static volatile String status="음성 캡처 미실행"; private MediaProjection projection;private AudioRecord recorder;private volatile boolean running;private Thread worker;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){if(running||projection!=null)return START_NOT_STICKY;
 if(i==null){stopSelf();return START_NOT_STICKY;}
 NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("probe","Audio probe",NotificationManager.IMPORTANCE_LOW));
 PendingIntent stop=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
 startForeground(1,new Notification.Builder(this,"probe").setContentTitle("OpenSubOverlay 음성 시험").setContentText("앱에서 캡처를 종료할 수 있습니다.").setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentIntent(stop).build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
 try{Intent data=i.getParcelableExtra("data");projection=getSystemService(MediaProjectionManager.class).getMediaProjection(i.getIntExtra("result",0),data);
 projection.registerCallback(new MediaProjection.Callback(){public void onStop(){stopSelf();}},new Handler(Looper.getMainLooper()));
 AudioPlaybackCaptureConfiguration cfg=new AudioPlaybackCaptureConfiguration.Builder(projection).addMatchingUsage(AudioAttributes.USAGE_MEDIA).addMatchingUsage(AudioAttributes.USAGE_GAME).addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build();
 int n=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(n<=0)throw new IllegalStateException("Buffer "+n);
 recorder=new AudioRecord.Builder().setAudioFormat(new AudioFormat.Builder().setSampleRate(16000).setChannelMask(AudioFormat.CHANNEL_IN_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()).setBufferSizeInBytes(Math.max(n,6400)).setAudioPlaybackCaptureConfig(cfg).build();
 recorder.startRecording();running=true;worker=new Thread(()->measure());worker.start();
 }catch(Exception e){status="캡처 실패: "+e;stopSelf();}return START_NOT_STICKY;}
 private void measure(){short[] a=new short[1600];long total=0,nonzero=0;int max=0;AudioRecord r=recorder;while(running){int n=r.read(a,0,a.length);if(n<=0){if(running)status="read 오류 "+n;break;}double sum=0;for(int j=0;j<n;j++){int v=a[j];sum+=(double)v*v;if(v!=0)nonzero++;max=Math.max(max,Math.abs(v));}total+=n;status=String.format(java.util.Locale.US,"PCM samples: %d\nNonzero: %d\nRMS: %.1f\nPeak ever: %d",total,nonzero,Math.sqrt(sum/n),max);}}
 public void onDestroy(){running=false;if(recorder!=null){try{recorder.stop();}catch(Exception ignored){}if(worker!=null)try{worker.join(1000);}catch(InterruptedException ignored){}recorder.release();recorder=null;}if(projection!=null){projection.stop();projection=null;}super.onDestroy();}
}