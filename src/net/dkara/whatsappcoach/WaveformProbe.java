package net.dkara.whatsappcoach;

import android.accessibilityservice.AccessibilityService;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.os.*;
import java.util.Arrays;

/** Examines visible waveform pixels only. No audio or screenshots are saved. */
final class WaveformProbe {
 static final int UNKNOWN=-1,PENDING=0,SOUND=1,FLAT=2;
 private final AccessibilityService service;
 private final Runnable onMeasured;
 private final WaveformDecision decision=new WaveformDecision();
 private String key="";
 private volatile int result=PENDING,generation=0;
 private volatile boolean busy=false;
 private long checkedAt=0;
 WaveformProbe(AccessibilityService service,Runnable onMeasured){this.service=service;this.onMeasured=onMeasured;}
 synchronized void reset(){decision.reset();key="";result=PENDING;checkedAt=0;busy=false;generation++;}
 int inspect(String nextKey,int windowId,Rect window,Rect wave,int seconds){
  if(Build.VERSION.SDK_INT<34)return UNKNOWN;
  if(!nextKey.equals(key)){reset();key=nextKey;}
  long now=SystemClock.uptimeMillis();
  long interval=result==PENDING?450:5000;
  if(!busy&&now-checkedAt>=interval){
   busy=true;checkedAt=now;final int token=generation;
   final Rect area=new Rect(wave),frame=new Rect(window);
   try{service.takeScreenshotOfWindow(windowId,PixelWorker.EXECUTOR,new AccessibilityService.TakeScreenshotCallback(){
    @Override public void onSuccess(AccessibilityService.ScreenshotResult screenshot){
     HardwareBuffer buffer=screenshot.getHardwareBuffer();Bitmap hardware=null,bitmap=null;
     try{
      if(token!=generation)return;
      hardware=Bitmap.wrapHardwareBuffer(buffer,screenshot.getColorSpace());
      if(hardware==null){return;}
      bitmap=hardware.copy(Bitmap.Config.ARGB_8888,false);
      Rect crop=new Rect(area);crop.offset(-frame.left,-frame.top);
      // Window screenshots have the dimensions of the selected window.
      float sx=bitmap.getWidth()/(float)Math.max(1,frame.width()),sy=bitmap.getHeight()/(float)Math.max(1,frame.height());
      crop.set(Math.round(crop.left*sx),Math.round(crop.top*sy),Math.round(crop.right*sx),Math.round(crop.bottom*sy));
      int measured=classify(bitmap,crop,seconds);
      synchronized(WaveformProbe.this){if(token==generation)result=decision.accept(measured);}
     }catch(Exception error){android.util.Log.w("ArrowCoach","Waveform unavailable: "+error.getClass().getSimpleName());}
     finally{if(bitmap!=null)bitmap.recycle();if(hardware!=null)hardware.recycle();buffer.close();if(token==generation){busy=false;onMeasured.run();}}
    }
    @Override public void onFailure(int error){if(token!=generation)return;busy=false;android.util.Log.w("ArrowCoach","Waveform screenshot unavailable: "+error);}
   });}catch(Exception error){busy=false;}
  }
  return result;
 }
 private int classify(Bitmap bitmap,Rect crop,int seconds){
  if(seconds<0||crop.width()<40||crop.height()<8||!new Rect(0,0,bitmap.getWidth(),bitmap.getHeight()).contains(crop)){android.util.Log.w("ArrowCoach","Waveform crop unavailable "+crop.toShortString()+" bitmap="+bitmap.getWidth()+"x"+bitmap.getHeight());return UNKNOWN;}
  // Exclude the seek thumb. The remaining marks encode sound amplitude.
  int left=crop.left+Math.round(crop.width()*.12f),right=crop.right-Math.round(crop.width()*.03f);
  int width=right-left,height=crop.height();
  int[] red=new int[width*2],green=new int[width*2],blue=new int[width*2];int samples=0;
  for(int x=left;x<right;x++)for(int y:new int[]{crop.top,crop.bottom-1}){int c=bitmap.getPixel(x,y);red[samples]=Color.red(c);green[samples]=Color.green(c);blue[samples]=Color.blue(c);samples++;}
  Arrays.sort(red,0,samples);Arrays.sort(green,0,samples);Arrays.sort(blue,0,samples);
  int br=red[samples/2],bg=green[samples/2],bb=blue[samples/2];
  int[] heights=new int[width];int count=0;
  for(int x=left;x<right;x++){
   boolean[] marks=new boolean[height];
   for(int y=crop.top;y<crop.bottom;y++){
    int c=bitmap.getPixel(x,y);int difference=Math.abs(Color.red(c)-br)+Math.abs(Color.green(c)-bg)+Math.abs(Color.blue(c)-bb);
    marks[y-crop.top]=difference>42;
   }
   int stroke=WaveformShape.height(marks);
   if(stroke>0)heights[count++]=stroke;
  }
  if(count<width*.18f){android.util.Log.w("ArrowCoach","Waveform marks unavailable count="+count+" width="+width);return UNKNOWN;} // No readable waveform, not proof of silence.
  Arrays.sort(heights,0,count);
  float p95=heights[Math.min(count-1,(int)(count*.95f))]/(float)height;
  float peak=heights[count-1]/(float)height;
  boolean flat=p95<=(seconds<=2?.28f:.22f)&&peak<=.36f;
  android.util.Log.i("ArrowCoach","Waveform seconds="+seconds+" height="+height+" p95="+p95+" peak="+peak+" flat="+flat);
  return flat?FLAT:SOUND;
 }
}
