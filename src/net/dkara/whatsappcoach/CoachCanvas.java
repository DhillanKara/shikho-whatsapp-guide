package net.dkara.whatsappcoach;
import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.view.View;
import java.util.*;

class CoachCanvas extends View {
 private static final float GUIDE_TEXT_SIZE=22.5f;
 private final Paint paint=new Paint(3);
 private final TextPaint words=new TextPaint(3);
 private final Path arrowPath=new Path();
 private StaticLayout cachedText,replyText;
 private int replyWidth=-1;
 private float replyDensity=-1,replyTextSize=-1;
 private final Rect replyMic=new Rect();
 private String cachedLabel="";
 private int cachedMaxWidth=-1,cachedInnerWidth;
 private float cachedDensity=-1,cachedTextSize=-1;
 private boolean cachedDocked;

 private final Rect target=new Rect(),actionTarget=new Rect(),captionDock=new Rect();
 private final ArrayList<Rect> group=new ArrayList<>();
 private final int green=0xFF25D366,ownGreen=0xFF075E3B,red=0xFFCF2831,ink=0xFF222A23;
 private String label="",mode="";
 private boolean ownGroup=false,darkSurface=false;
 int recordSeconds=0;
 private float dp(float n){return n*getResources().getDisplayMetrics().density;}
 CoachCanvas(Context c){super(c);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);setWillNotDraw(false);}
 void update(Rect rect,String text,String state){target.set(rect);replyMic.setEmpty();actionTarget.setEmpty();captionDock.setEmpty();group.clear();label=text;mode=state;invalidate();}
 void setCaptionDock(Rect rect,boolean dark){captionDock.set(rect);darkSurface=dark;invalidate();}
 void setReplyMic(Rect rect){replyMic.set(rect);invalidate();}
 void setActionTarget(Rect rect){actionTarget.set(rect);invalidate();}
 void setMessageGroup(List<Rect> boxes,boolean own){group.clear();for(Rect box:boxes)group.add(new Rect(box));ownGroup=own;invalidate();}
 private RectF local(Rect rect,int[] origin){RectF result=new RectF(rect);result.offset(-origin[0],-origin[1]);return result;}
 private void outline(Canvas c,RectF rect,int color,float width){
  paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(width));paint.setColor(color);paint.setStrokeCap(Paint.Cap.BUTT);
  c.drawRoundRect(rect,dp(14),dp(14),paint);
 }
 private RectF playTarget(RectF button){
  // Centre the still Play ring on the triangle, not the larger touch area.
  float radius=dp(22),cx=button.centerX()-button.width()*.055f,cy=button.centerY();
  return new RectF(cx-radius,cy-radius,cx+radius,cy+radius);
 }
 private RectF visualAction(RectF touch){
  if((mode.equals("play")||mode.equals("receivedDone")))return playTarget(touch);
  // Download is an unfilled glyph within a large touch area, not a round button.
  if(mode.equals("download"))return new RectF(touch.centerX()-dp(10),touch.centerY()-dp(10),touch.centerX()+dp(10),touch.centerY()+dp(10));
  return new RectF(touch);
 }
 private float arrowBounce(){
  float phase=(android.os.SystemClock.uptimeMillis()%1200)/1200f;
  return dp(4)*(float)(.5-.5*Math.cos(phase*Math.PI*2));
 }
 private void playSideConnector(Canvas c,RectF card,RectF control,int color){
  float tipX=GuidePlacement.afterEdge(control.right,dp(8),arrowBounce()),tipY=control.centerY();
  float baseX=tipX+dp(20),outer=GuidePlacement.sideBend(getWidth(),card.right,control.right,dp(40),dp(12));
  Path path=arrowPath;path.reset();path.moveTo(card.right-dp(2),card.centerY());
  path.cubicTo(outer,card.centerY(),outer,tipY,baseX,tipY);
  paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setStrokeWidth(dp(18));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStrokeWidth(dp(12));paint.setColor(color);c.drawPath(path,paint);
  path.reset();path.moveTo(tipX,tipY);path.lineTo(baseX,tipY-dp(18));path.lineTo(baseX,tipY+dp(18));path.close();
  paint.setStrokeWidth(dp(6));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawPath(path,paint);paint.setStrokeCap(Paint.Cap.BUTT);
 }
 private void connector(Canvas c,RectF card,RectF control,int color,boolean right){
  // A bottom note can leave almost no vertical room between Play and the dock.
  // Keep a full-size arrow by approaching the same circle from its right side.
  if((mode.equals("play")||mode.equals("receivedDone"))&&!right&&GuidePlacement.playNeedsSideRoute(card.top,control.bottom,dp(8),dp(48))){playSideConnector(c,card,control,color);return;}
  float bounce=arrowBounce(),tipX,tipY,startX,startY,dx=0,dy=0;
  if(right){
   dx=1;tipX=GuidePlacement.beforeEdge(control.left,dp(8),bounce);tipY=control.centerY();
   startX=card.right-dp(2);startY=Math.max(card.top+dp(12),Math.min(card.bottom-dp(12),tipY));
  }else if(card.centerY()>control.centerY()){
   dy=-1;tipX=control.centerX();tipY=GuidePlacement.afterEdge(control.bottom,dp(8),bounce);
   startX=Math.max(card.left+dp(16),Math.min(card.right-dp(16),tipX));startY=card.top+dp(2);
  }else{
   dy=1;tipX=control.centerX();tipY=GuidePlacement.beforeEdge(control.top,dp(8),bounce);
   startX=Math.max(card.left+dp(16),Math.min(card.right-dp(16),tipX));startY=card.bottom-dp(2);
  }
  float distance=right?tipX-startX:(tipY-startY)*dy;
  if(distance<=dp(8))return;
  float head=Math.min(dp(20),distance*.5f),half=Math.min(dp(18),head*.9f);
  float baseX=tipX-dx*head,baseY=tipY-dy*head;
  Path path=arrowPath;path.reset();path.moveTo(startX,startY);
  if(right){float bend=(startX+baseX)/2;path.cubicTo(bend,startY,bend,baseY,baseX,baseY);}
  else{float bend=(startY+baseY)/2;path.cubicTo(startX,bend,baseX,bend,baseX,baseY);}
  paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setStrokeWidth(dp(18));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStrokeWidth(dp(12));paint.setColor(color);c.drawPath(path,paint);
  path.reset();path.moveTo(tipX,tipY);path.lineTo(baseX-dy*half,baseY+dx*half);path.lineTo(baseX+dy*half,baseY-dx*half);path.close();
  paint.setStrokeWidth(dp(6));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawPath(path,paint);paint.setStrokeCap(Paint.Cap.BUTT);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(label.isEmpty()||getWidth()==0)return;
  int[] origin=new int[2];getLocationOnScreen(origin);
  RectF ring=local(target,origin);boolean recordingCard=mode.equals("record"),hasTarget=!target.isEmpty()&&!recordingCard;
  boolean silentOwn=mode.equals("silentOwn"),warning=silentOwn||mode.equals("retry"),listening=mode.equals("listening"),own=mode.equals("done"),receivedDone=mode.equals("receivedDone");
  int actionColor=mode.equals("retry")?red:green;
  if(!group.isEmpty()){
   Rect combined=new Rect();for(Rect box:group)combined.union(box);
   RectF r=local(combined,origin);r.inset(-dp(3),-dp(3));outline(c,r,ownGroup?ownGreen:green,5);
  }
  if(hasTarget){
   if((mode.equals("play")||mode.equals("receivedDone"))){
    RectF play=playTarget(ring);paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(dp(6));paint.setColor(Color.WHITE);c.drawCircle(play.centerX(),play.centerY(),dp(22),paint);
    paint.setStrokeWidth(dp(3));paint.setColor(green);c.drawCircle(play.centerX(),play.centerY(),dp(22),paint);
   }
   if(silentOwn){RectF r=new RectF(ring);r.inset(-dp(5),-dp(5));outline(c,r,red,5);}
   else if(own&&group.isEmpty()){RectF r=new RectF(ring);r.inset(-dp(5),-dp(5));outline(c,r,ownGreen,5);}
  }
  RectF anchor=!group.isEmpty()?local(group.get(0),origin):ring;
  boolean groupCaption=own||receivedDone||((mode.equals("play")||mode.equals("receivedDone"))&&!replyMic.isEmpty());
  boolean docked=!captionDock.isEmpty()&&!groupCaption&&!silentOwn&&!mode.equals("volume"),replyDock=docked&&mode.equals("reply");RectF dock=docked?local(captionDock,origin):new RectF();
  // A compact Gujarati caption occupies the typing bar.
  float dockTextLeft=docked?dock.left+dp(8):0;
  int maxWidth=(int)(docked?Math.max(dp(80),dock.right-dp(replyDock?40:8)-dockTextLeft-dp(replyDock?20:28)):Math.min(dp(315),getWidth()-dp(mode.equals("volume")?120:52)));
  String displayLabel=docked&&!replyDock?label.split("\\n")[0]:label;
  words.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));words.setTextSize(dp(GUIDE_TEXT_SIZE));words.setColor(warning?0xFF91111E:ink);
  if(cachedText==null||!displayLabel.equals(cachedLabel)||maxWidth!=cachedMaxWidth||docked!=cachedDocked||dp(1)!=cachedDensity||words.getTextSize()!=cachedTextSize){
   if(replyDock)android.util.Log.i("ArrowCoach","Reply text pixels="+words.measureText(displayLabel)+" available="+maxWidth);
   cachedInnerWidth=Math.min(maxWidth,(int)Math.ceil(words.measureText(displayLabel))+2);
   cachedText=StaticLayout.Builder.obtain(displayLabel,0,displayLabel.length(),words,cachedInnerWidth).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(recordingCard).setEllipsize(TextUtils.TruncateAt.END).setMaxLines(2).build();
   cachedLabel=displayLabel;cachedMaxWidth=maxWidth;cachedDocked=docked;cachedDensity=dp(1);cachedTextSize=words.getTextSize();
  }
  int innerWidth=cachedInnerWidth;StaticLayout text=cachedText;
  float width=innerWidth+dp(replyDock?20:28),height=text.getHeight()+dp(recordingCard?16:8);
  float left=Math.max(dp(12),Math.min(getWidth()-width-dp(12),anchor.centerX()-width/2));
  float top=anchor.top-height-dp(35);
  if(top<dp(70))top=Math.max(dp(70),anchor.top+dp(12));
  top=Math.min(getHeight()-height-dp(42),top);
  RectF visibleAction=visualAction(ring);
  if(silentOwn&&!actionTarget.isEmpty()){
   RectF mic=local(actionTarget,origin);
   left=Math.max(dp(12),Math.min(getWidth()-width-dp(12),mic.centerX()-width/2));
   top=GuidePlacement.warningCaptionTop(ring.top,dp(12),height);
  }else if(hasTarget&&!docked&&!own&&!listening){
   if(mode.equals("volume")){
    left=Math.max(dp(12),visibleAction.left-dp(64)-width);
    top=Math.max(dp(70),visibleAction.centerY()-height/2);
   }else{
    top=GuidePlacement.captionAboveArrow(visibleAction.top,dp(8),dp(mode.equals("retry")?32:48),0,height);
    if(top<dp(70))top=visibleAction.bottom+dp(56);
   }
  }
  float dockLeft=docked?GuidePlacement.cardLeft(dock.left+dp(8),dock.right-dp(8),anchor.left,width,playTarget(ring).centerX(),(mode.equals("play")||mode.equals("receivedDone")),dp(12)):0;
  if(replyDock)dockLeft=dock.left+dp(8);
  RectF card=docked?new RectF(dockLeft,dock.centerY()-height/2-dp(8),dockLeft+width,dock.centerY()+height/2-dp(8)):new RectF(left,top,left+width,top+height);
  if(replyDock)card.offset(0,dp(8));
  if(groupCaption){
   float right=Math.min(getWidth()-dp(12),anchor.right);
   float above=Math.max(dp(70),anchor.top-height-dp(10));
   card.set(Math.max(dp(12),right-width),above,Math.max(dp(12),right-width)+width,above+height);
  }
  if(recordingCard){
   float recordWidth=Math.min(dp(340),getWidth()-dp(40)),recordHeight=Math.max(dp(112),text.getHeight()+dp(40));
   card.set((getWidth()-recordWidth)/2,(getHeight()-recordHeight)/2,(getWidth()+recordWidth)/2,(getHeight()+recordHeight)/2);
  }
  if(silentOwn&&!actionTarget.isEmpty())connector(c,card,local(actionTarget,origin),red,false);
  else if(hasTarget&&!own&&!listening)connector(c,card,visibleAction,actionColor,mode.equals("volume")||replyDock);
  // Cards are drawn after arrows: an arrow can never cover the instruction text.
  float cardCorner=recordingCard?card.height()/2:dp(12);
  paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);paint.setColor(warning?0xFFFFDEDF:0xFFFFD740);paint.setShadowLayer(dp((docked||recordingCard)?10:5),0,dp(3),0x66000000);c.drawRoundRect(card,cardCorner,cardCorner,paint);paint.clearShadowLayer();
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(warning?red:ownGreen);c.drawRoundRect(card,cardCorner,cardCorner,paint);
  paint.setStyle(Paint.Style.FILL);
  float textX=recordingCard?card.centerX()-innerWidth/2f:card.left+dp(replyDock?10:14);
  float textY=card.top+Math.max(0,(card.height()-text.getHeight())/2);
  c.save();c.translate(textX,textY);text.draw(c);c.restore();
  if(!replyMic.isEmpty()&&!captionDock.isEmpty())drawReply(c,origin);
  if(((hasTarget&&!own&&!listening)||(!replyMic.isEmpty()))&&getVisibility()==View.VISIBLE)postInvalidateOnAnimation();
 }
 private void drawReply(Canvas c,int[] origin){
  RectF dock=local(captionDock,origin),mic=local(replyMic,origin);
  String label="વોઇસ મેસેજ કરો છો તો ઝાલો";
  words.setTextSize(dp(GUIDE_TEXT_SIZE));words.setColor(ink);words.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
  int max=Math.max((int)dp(80),(int)(dock.width()-dp(68)));
  if(replyText==null||replyWidth!=max||replyDensity!=dp(1)||replyTextSize!=words.getTextSize()){
   android.util.Log.i("ArrowCoach","Reply text pixels="+words.measureText(label)+" available="+max);
   int width=Math.min(max,(int)Math.ceil(words.measureText(label))+2);
   replyText=StaticLayout.Builder.obtain(label,0,label.length(),words,width).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).build();replyWidth=max;replyDensity=dp(1);replyTextSize=words.getTextSize();
  }
  float width=replyText.getWidth()+dp(20),height=replyText.getHeight()+dp(8);
  RectF card=new RectF(dock.left+dp(8),dock.centerY()-height/2,dock.left+dp(8)+width,dock.centerY()+height/2);
  connector(c,card,mic,green,true);
  paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);paint.setColor(0xFFFFD740);paint.setShadowLayer(dp(10),0,dp(3),0x66000000);c.drawRoundRect(card,dp(12),dp(12),paint);paint.clearShadowLayer();
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(ownGreen);c.drawRoundRect(card,dp(12),dp(12),paint);paint.setStyle(Paint.Style.FILL);
  c.save();c.translate(card.left+dp(10),card.top+(height-replyText.getHeight())/2);replyText.draw(c);c.restore();
 }

}
