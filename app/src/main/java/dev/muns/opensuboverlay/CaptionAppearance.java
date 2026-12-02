package dev.muns.opensuboverlay;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.input.InputManager;
import android.os.Build;
import android.view.WindowManager;
import android.widget.TextView;
final class CaptionAppearance {
 static final String KEY="captionBackgroundOpacity";
 static final int DEFAULT=80;
 static int clamp(int percent){return Math.max(0,Math.min(100,percent));}
 static float touchLimit(Context context){
  if(Build.VERSION.SDK_INT<31)return 1f;
  InputManager input=context.getSystemService(InputManager.class);
  return input==null?0.8f:input.getMaximumObscuringOpacityForTouch();
 }
 static int read(SharedPreferences p){return clamp(p.getInt(KEY,DEFAULT));}
 static void configure(Context context,TextView view,WindowManager.LayoutParams params,int percent){
  float requested=clamp(percent)/100f;
  float limit=touchLimit(context);
  // Preserve touch pass-through at or below the system limit; above it the user
  // explicitly prefers an opaque caption. Only the wrap-content area is affected.
  params.alpha=requested<=limit&&limit>0?limit:1f;
  int bgAlpha=Math.round(255*requested/params.alpha);
  view.setBackgroundColor(bgAlpha<<24);
 }
 static void update(Context context,TextView view,WindowManager wm,int percent){
  if(view==null)return;
  if(!(view.getLayoutParams() instanceof WindowManager.LayoutParams))return;
  WindowManager.LayoutParams params=(WindowManager.LayoutParams)view.getLayoutParams();
  configure(context,view,params,percent);
  wm.updateViewLayout(view,params);
 }
}
