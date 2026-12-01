package net.dkara.whatsappcoach;
import android.accessibilityservice.AccessibilityService;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.os.*;
import java.util.*;

/** Reads only the coloured seek indicator. No images or audio are stored. */
final class PlayedProbe {
 static final int UNKNOWN=0,UNPLAYED=1,PLAYED=2,RESUME=3;
 private final AccessibilityService service;
 private final Runnable changed;
 private String key="";
 private volatile int generation=0;
 private volatile boolean busy=false;
 private long checkedAt=0;
 private volatile int[] states=new int[0];
 PlayedProbe(AccessibilityService service,Runnable changed){this.service=service;this.changed=changed;}
 synchronized void reset(){generation++;key="";busy=false;checkedAt=0;states=new int[0];}
 int[] inspect(String next,int windowId,Rect window,ArrayList<Rect> indicators){
  if(!next.equals(key)){reset();key=next;states=new int[indicators.size()];}
  if(Build.VERSION.SDK_INT<34||window.isEmpty())return states.clone();
  long now=SystemClock.uptimeMillis();
  if(busy||now-checkedAt<1200)return states.clone();
  busy=true;checkedAt=now;final int token=generation;
  final int[] previous=states.clone();
  final Rect frame=new Rect(window);final ArrayList<Rect> areas=new ArrayList<>();for(Rect r:indicators)areas.add(new Rect(r));
  try{service.takeScreenshotOfWindow(windowId,PixelWorker.EXECUTOR,new AccessibilityService.TakeScreenshotCallback(){
   public void onSuccess(AccessibilityService.ScreenshotResult shot){
    HardwareBuffer buffer=shot.getHardwareBuffer();Bitmap hardware=null,bitmap=null;
    try{
     if(token!=generation)return;
     hardware=Bitmap.wrapHardwareBuffer(buffer,shot.getColorSpace());if(hardware==null)return;
     bitmap=hardware.copy(Bitmap.Config.ARGB_8888,false);
     float sx=bitmap.getWidth()/(float)frame.width(),sy=bitmap.getHeight()/(float)frame.height();
     // Same message identity: a missed frame is not a change of played status.
     int[] nextStates=previous.clone();
     for(int i=0;i<areas.size();i++){
      Rect a=areas.get(i);Rect crop=new Rect(Math.round((a.left-frame.left)*sx),Math.round((a.top-frame.top)*sy),Math.round((a.right-frame.left)*sx),Math.round((a.bottom-frame.top)*sy));
      if(!new Rect(0,0,bitmap.getWidth(),bitmap.getHeight()).contains(crop))continue;
      int blue=0,green=0,blueLeft=crop.right,blueRight=crop.left;
      for(int y=crop.top;y<crop.bottom;y++)for(int x=crop.left;x<crop.right;x++){
       int c=bitmap.getPixel(x,y),r=Color.red(c),g=Color.green(c),b=Color.blue(c);
       if(g>95&&b>110&&g>r*1.25f&&b>r*1.5f&&b>g*.90f){blue++;blueLeft=Math.min(blueLeft,x);blueRight=Math.max(blueRight,x);}
       else if(g>95&&g>r*1.4f&&g>b*1.12f)green++;
      }
      int minimum=Math.max(6,Math.round(crop.height()*crop.height()*.06f));
      if(blue>=minimum&&blue>green*2){
       // WhatsApp turns blue when playback starts, including a note paused midway.
       // A coloured marker within the track means there is still audio to resume.
       float progress=((blueLeft+blueRight)/2f-crop.left)/Math.max(1,crop.width());
       nextStates[i]=progress>.035f&&progress<.97f?RESUME:PLAYED;
      }
      else if(green>=minimum&&green>blue*2)nextStates[i]=UNPLAYED;
     }
     synchronized(PlayedProbe.this){if(token==generation&&!Arrays.equals(states,nextStates)){states=nextStates;android.util.Log.i("ArrowCoach","Voice played states="+Arrays.toString(states));changed.run();}}
    }finally{if(bitmap!=null)bitmap.recycle();if(hardware!=null)hardware.recycle();buffer.close();if(token==generation)busy=false;}
   }
   public void onFailure(int error){if(token==generation){busy=false;android.util.Log.i("ArrowCoach","Played screenshot unavailable; keeping known state, code="+error);}}
  });}catch(Exception error){busy=false;}
  return states.clone();
 }
}
