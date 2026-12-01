package net.dkara.whatsappcoach;

import android.app.*;
import android.content.*;
import android.os.*;

/** A session the user starts explicitly; never restored after task removal. */
public class GuideSessionService extends Service {
 public static boolean running=false;
 public static String mode="full";
 private static final String CHANNEL="guide_session";
 @Override public IBinder onBind(Intent intent){return null;}
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent==null){endSession();stopSelf();return START_NOT_STICKY;}
  NotificationManager manager=getSystemService(NotificationManager.class);
  NotificationChannel channel=new NotificationChannel(CHANNEL,"Guide is on",NotificationManager.IMPORTANCE_LOW);
  channel.setSound(null,null);manager.createNotificationChannel(channel);
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification notification=new Notification.Builder(this,CHANNEL)
   .setSmallIcon(android.R.drawable.ic_menu_help).setContentTitle("Guide is on · માર્ગદર્શન ચાલુ છે")
   .setContentText("Swipe this app away from recent apps to stop.").setContentIntent(open)
   .setOngoing(true).setCategory(Notification.CATEGORY_SERVICE).build();
  startForeground(1,notification);
  mode="reply".equals(intent.getStringExtra("mode"))?"reply":"full";running=true;
  if(CoachService.live!=null)CoachService.live.startGuide(mode);
  android.util.Log.i("ArrowCoach","Guide session started");
  return START_NOT_STICKY;
 }
 private void endSession(){
  running=false;
  if(CoachService.live!=null)CoachService.live.endSessionOverlay();
  stopForeground(STOP_FOREGROUND_REMOVE);
 }
 @Override public void onTaskRemoved(Intent rootIntent){
  android.util.Log.i("ArrowCoach","App swiped away: stopping guide");
  endSession();stopSelf();
 }
 @Override public void onDestroy(){endSession();android.util.Log.i("ArrowCoach","Guide session stopped");super.onDestroy();}
}
