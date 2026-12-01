package net.dkara.whatsappcoach;
import android.accessibilityservice.AccessibilityService;
import android.content.res.Configuration;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.os.*;

/** Samples the actual received bubble colour, including WhatsApp theme overrides. */
final class ChatThemeProbe {
 private final AccessibilityService service;
 private volatile Boolean dark;
 private long checkedAt=0;
 private volatile int generation=0,lastWindow=-1;
 private volatile boolean busy=false;
 ChatThemeProbe(AccessibilityService service){this.service=service;}
 boolean isDark(){return dark!=null?dark:(service.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}
 void reset(){generation++;busy=false;checkedAt=0;lastWindow=-1;}
 void inspect(int windowId,Rect window,Rect bubble){
  if(Build.VERSION.SDK_INT<34||bubble.isEmpty()||window.isEmpty())return;
  if(windowId!=lastWindow){reset();lastWindow=windowId;}
  long now=SystemClock.uptimeMillis();if(busy||now-checkedAt<5000)return;
  busy=true;checkedAt=now;final int token=generation;
  final Rect frame=new Rect(window),box=new Rect(bubble);
  try{service.takeScreenshotOfWindow(windowId,PixelWorker.EXECUTOR,new AccessibilityService.TakeScreenshotCallback(){
   @Override public void onSuccess(AccessibilityService.ScreenshotResult screenshot){
    HardwareBuffer buffer=screenshot.getHardwareBuffer();Bitmap hardware=null,bitmap=null;
    try{
     if(token!=generation)return;
     hardware=Bitmap.wrapHardwareBuffer(buffer,screenshot.getColorSpace());if(hardware==null)return;
     bitmap=hardware.copy(Bitmap.Config.ARGB_8888,false);
     float scaleX=bitmap.getWidth()/(float)frame.width(),scaleY=bitmap.getHeight()/(float)frame.height();
     float density=service.getResources().getDisplayMetrics().density;
     int x=Math.round((box.left+density*12-frame.left)*scaleX),y=Math.round((box.top+density*8-frame.top)*scaleY);
     if(x<1||y<1||x>=bitmap.getWidth()-1||y>=bitmap.getHeight()-1)return;
     float light=0;
     for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){int c=bitmap.getPixel(x+dx,y+dy);light+=.2126f*Color.red(c)+.7152f*Color.green(c)+.0722f*Color.blue(c);}
     if(token==generation)dark=light/9<140;
    }finally{if(bitmap!=null)bitmap.recycle();if(hardware!=null)hardware.recycle();buffer.close();if(token==generation)busy=false;}
   }
   @Override public void onFailure(int error){if(token==generation)busy=false;}
  });}catch(Exception error){busy=false;}
 }
}
