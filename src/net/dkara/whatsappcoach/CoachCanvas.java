package net.dkara.whatsappcoach;
import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.view.View;
import java.util.*;

class CoachCanvas extends View {
 /** One arrow size everywhere (dp): white outline, coloured line, head length, head half-width, head outline. */
 /** Arrows are drawn 80% solid so a little of the chat shows through them. Caption cards stay fully solid. */
 private static final int ARROW_ALPHA=204;
 private static final int ARROW_OUTLINE=12,ARROW_LINE=8,ARROW_HEAD=14,ARROW_HALF=12,ARROW_HEAD_OUTLINE=4;
 static final float GUIDE_TEXT_SIZE=22.5f;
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
 private final java.util.ArrayList<Rect> unread=new java.util.ArrayList<>();
 /** Chat-list rows with unread messages, outlined in red. */
 void setUnread(java.util.List<Rect> rows){
  unread.clear();if(rows==null){invalidate();return;}
  // Neighbouring unread chats become one box, with one tag underneath.
  java.util.ArrayList<Rect> sorted=new java.util.ArrayList<>(rows);java.util.Collections.sort(sorted,(x,y)->x.top-y.top);
  for(Rect row:sorted){
   Rect last=unread.isEmpty()?null:unread.get(unread.size()-1);
   if(last!=null&&row.top-last.bottom<dp(12))last.union(row);else unread.add(new Rect(row));
  }
  invalidate();
 }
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
  color=red; // Every arrow is red.
  float tipX=GuidePlacement.afterEdge(control.right,dp(8),arrowBounce()),tipY=control.centerY();
  float baseX=tipX+dp(ARROW_HEAD),outer=GuidePlacement.sideBend(getWidth(),card.right,control.right,dp(40),dp(12));
  Path path=arrowPath;path.reset();path.moveTo(card.right-dp(2),card.centerY());
  path.cubicTo(outer,card.centerY(),outer,tipY,baseX,tipY);
  int layer=c.saveLayerAlpha(null,ARROW_ALPHA);
  paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setStrokeWidth(dp(ARROW_OUTLINE));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStrokeWidth(dp(ARROW_LINE));paint.setColor(color);c.drawPath(path,paint);
  path.reset();path.moveTo(tipX,tipY);path.lineTo(baseX,tipY-dp(ARROW_HALF));path.lineTo(baseX,tipY+dp(ARROW_HALF));path.close();
  paint.setStrokeWidth(dp(ARROW_HEAD_OUTLINE));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawPath(path,paint);paint.setStrokeCap(Paint.Cap.BUTT);
  c.restoreToCount(layer);
 }
 private void drawArrow(Canvas c,Path path,float tipX,float tipY,float baseX,float baseY,float dx,float dy,float half,int color){
  color=red; // Every arrow is red.
  int layer=c.saveLayerAlpha(null,ARROW_ALPHA);
  paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setStrokeWidth(dp(ARROW_OUTLINE));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStrokeWidth(dp(ARROW_LINE));paint.setColor(color);c.drawPath(path,paint);
  path.reset();path.moveTo(tipX,tipY);path.lineTo(baseX-dy*half,baseY+dx*half);path.lineTo(baseX+dy*half,baseY-dx*half);path.close();
  paint.setStrokeWidth(dp(ARROW_HEAD_OUTLINE));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawPath(path,paint);paint.setStrokeCap(Paint.Cap.BUTT);
  c.restoreToCount(layer);
 }
 /** Curved arrow from under the caption's last words into the Play circle at its 2 o'clock. */
 private void playUnderConnector(Canvas c,RectF card,RectF control,int color){
  RectF play=control;
  float bounce=arrowBounce(),r=play.width()/2+dp(6)-bounce,dx=-.866f,dy=.5f;
  float tipX=play.centerX()-dx*r,tipY=play.centerY()-dy*r;
  float head=dp(ARROW_HEAD),half=dp(ARROW_HALF),baseX=tipX-dx*head,baseY=tipY-dy*head;
  // Start under the left part of the words, close to Play, so the curve is short, clear and off the waveform.
  float startX=Math.max(card.left+dp(16),Math.min(card.right-dp(16),baseX+dp(40)));
  float startY=card.bottom-dp(2);
  if(baseY-startY<dp(4)){playSideConnector(c,card,control,color);return;}
  Path path=arrowPath;path.reset();path.moveTo(startX,startY);
  path.cubicTo(startX,startY+(baseY-startY)*.5f,baseX-dx*dp(22),baseY-dy*dp(22),baseX,baseY);
  drawArrow(c,path,tipX,tipY,baseX,baseY,dx,dy,half,color);
 }
 private void connector(Canvas c,RectF card,RectF control,int color,boolean right){
  color=red; // Every arrow is red.
  // A bottom note can leave almost no vertical room between Play and the dock.
  // Keep a full-size arrow by approaching the same circle from its right side.
  if((mode.equals("play")||mode.equals("receivedDone"))&&!right&&GuidePlacement.playNeedsSideRoute(card.top,control.bottom,dp(8),dp(48))){playUnderConnector(c,card,control,color);return;}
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
  float head=Math.min(dp(ARROW_HEAD),distance*.5f),half=Math.min(dp(ARROW_HALF),head*.9f);
  float baseX=tipX-dx*head,baseY=tipY-dy*head;
  Path path=arrowPath;path.reset();path.moveTo(startX,startY);
  if(right){float bend=(startX+baseX)/2;path.cubicTo(bend,startY,bend,baseY,baseX,baseY);}
  else{float bend=(startY+baseY)/2;path.cubicTo(startX,bend,baseX,bend,baseX,baseY);}
  int layer=c.saveLayerAlpha(null,ARROW_ALPHA);
  paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setStrokeWidth(dp(ARROW_OUTLINE));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStrokeWidth(dp(ARROW_LINE));paint.setColor(color);c.drawPath(path,paint);
  path.reset();path.moveTo(tipX,tipY);path.lineTo(baseX-dy*half,baseY+dx*half);path.lineTo(baseX+dy*half,baseY-dx*half);path.close();
  paint.setStrokeWidth(dp(ARROW_HEAD_OUTLINE));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawPath(path,paint);paint.setStrokeCap(Paint.Cap.BUTT);
  c.restoreToCount(layer);
 }
 /** Shrinks the bold caption a little (never below 75%) so it stays on one line. */
 private void fitOneLine(String text,int max){
  float w=words.measureText(text);
  if(w>max)words.setTextSize(Math.max(dp(GUIDE_TEXT_SIZE)*.75f,words.getTextSize()*max/w));
 }
 /** Slim arrow that skims the top edge of the typing bar, over the paperclip and camera, into the mic. It stays below the chat so no message text is covered. */
 private void overConnector(Canvas c,RectF card,RectF mic,int color){
  color=red; // Every arrow is red.
  float bounce=arrowBounce(),r=mic.width()/2,dx=.94f,dy=.34f;
  float tipX=mic.centerX()-dx*(r+dp(3)-bounce),tipY=mic.centerY()-dy*(r+dp(3)-bounce);
  float startX=card.right-dp(2),startY=card.top+Math.min(dp(10),card.height()/2);
  if(tipX-startX<=dp(8))return;
  float head=dp(ARROW_HEAD),half=dp(ARROW_HALF),baseX=tipX-dx*head,baseY=tipY-dy*head;
  float peak=Math.min(card.top,mic.top)-dp(4);
  Path path=arrowPath;path.reset();path.moveTo(startX,startY);
  path.cubicTo(startX+dp(28),peak,baseX-dx*dp(28),Math.max(peak,baseY-dy*dp(28)),baseX,baseY);
  int layer=c.saveLayerAlpha(null,ARROW_ALPHA);
  paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setStrokeWidth(dp(ARROW_OUTLINE));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStrokeWidth(dp(ARROW_LINE));paint.setColor(color);c.drawPath(path,paint);
  path.reset();path.moveTo(tipX,tipY);path.lineTo(baseX-dy*half,baseY+dx*half);path.lineTo(baseX+dy*half,baseY-dx*half);path.close();
  paint.setStrokeWidth(dp(ARROW_HEAD_OUTLINE));paint.setColor(Color.WHITE);c.drawPath(path,paint);
  paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawPath(path,paint);paint.setStrokeCap(Paint.Cap.BUTT);
  c.restoreToCount(layer);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(getWidth()==0)return;
  int[] origin=new int[2];getLocationOnScreen(origin);
  for(Rect row:unread){
   RectF r=local(row,origin);r.inset(dp(4),dp(3));outline(c,r,red,6);
   // "New message" tag just below the red outline, on its right so the next chat's photo stays visible.
   String tag="નવો મેસેજ";words.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));words.setTextSize(dp(28));words.setColor(ink);
   float tw=words.measureText(tag),th=dp(46),tr=r.right-dp(4),top=r.bottom+dp(4);RectF t=new RectF(tr-tw-dp(20),top,tr,top+th);
   paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);paint.setColor(0xFFFFD740);c.drawRoundRect(t,th/2,th/2,paint);
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(red);c.drawRoundRect(t,th/2,th/2,paint);paint.setStyle(Paint.Style.FILL);
   android.graphics.Paint.FontMetrics fm=words.getFontMetrics();c.drawText(tag,t.left+dp(10),t.centerY()-(fm.ascent+fm.descent)/2,words);
  }
  if(label.isEmpty())return;
  RectF ring=local(target,origin);boolean recordingCard=mode.equals("record"),hasTarget=!target.isEmpty()&&!recordingCard;
  boolean silentOwn=mode.equals("silentOwn"),warning=silentOwn||mode.equals("retry"),listening=mode.equals("listening"),own=mode.equals("done"),receivedDone=mode.equals("receivedDone");
  int actionColor=mode.equals("retry")?red:green;
  if(!group.isEmpty()){
   Rect combined=new Rect();for(Rect box:group)combined.union(box);
   RectF r=local(combined,origin);r.inset(-dp(3),-dp(3));outline(c,r,red,5);
  }
  if(hasTarget){
   if((mode.equals("play")||mode.equals("receivedDone"))){
    RectF play=playTarget(ring);paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(dp(6));paint.setColor(Color.WHITE);c.drawCircle(play.centerX(),play.centerY(),dp(22),paint);
    paint.setStrokeWidth(dp(3));paint.setColor(red);c.drawCircle(play.centerX(),play.centerY(),dp(22),paint);
   }
   if(silentOwn){RectF r=new RectF(ring);r.inset(-dp(5),-dp(5));outline(c,r,red,5);}
   else if(own&&group.isEmpty()){RectF r=new RectF(ring);r.inset(-dp(5),-dp(5));outline(c,r,red,5);}
  }
  RectF anchor=!group.isEmpty()?local(group.get(0),origin):ring;
  boolean groupCaption=own||receivedDone||((mode.equals("play")||mode.equals("receivedDone"))&&!replyMic.isEmpty());
  boolean docked=!captionDock.isEmpty()&&!groupCaption&&!silentOwn&&!mode.equals("volume"),replyDock=docked&&mode.equals("reply");RectF dock=docked?local(captionDock,origin):new RectF();
  // A compact Gujarati caption occupies the typing bar.
  float dockTextLeft=docked?dock.left+dp(8):0;
  int maxWidth=(int)(docked?Math.max(dp(80),dock.right-dp(replyDock?4:8)-dockTextLeft-dp(replyDock?12:28)):Math.min(dp(315),getWidth()-dp(mode.equals("volume")?120:52)));
  String displayLabel=docked&&!replyDock?label.split("\\n")[0]:label;
  words.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));words.setTextSize(dp(GUIDE_TEXT_SIZE));words.setColor(warning?0xFF91111E:ink);
  if(replyDock)fitOneLine(displayLabel,maxWidth);
  if(cachedText==null||!displayLabel.equals(cachedLabel)||maxWidth!=cachedMaxWidth||docked!=cachedDocked||dp(1)!=cachedDensity||words.getTextSize()!=cachedTextSize){
   if(replyDock)android.util.Log.i("ArrowCoach","Reply text pixels="+words.measureText(displayLabel)+" available="+maxWidth);
   // Size the card to its widest line, not to all lines laid end to end.
   float widest=0;for(String line:displayLabel.split("\n"))widest=Math.max(widest,words.measureText(line));
   cachedInnerWidth=Math.min(maxWidth,(int)Math.ceil(widest)+2);
   cachedText=StaticLayout.Builder.obtain(displayLabel,0,displayLabel.length(),words,cachedInnerWidth).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(recordingCard).setEllipsize(TextUtils.TruncateAt.END).setMaxLines(replyDock?1:2).build();
   if(cachedText.getLineCount()>1){float used=0;for(int i=0;i<cachedText.getLineCount();i++)used=Math.max(used,cachedText.getLineWidth(i));
    int snug=(int)Math.ceil(used)+2;if(snug<cachedInnerWidth){cachedInnerWidth=snug;cachedText=StaticLayout.Builder.obtain(displayLabel,0,displayLabel.length(),words,cachedInnerWidth).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(recordingCard).setEllipsize(TextUtils.TruncateAt.END).setMaxLines(2).build();}}
   cachedLabel=displayLabel;cachedMaxWidth=maxWidth;cachedDocked=docked;cachedDensity=dp(1);cachedTextSize=words.getTextSize();
  }
  int innerWidth=cachedInnerWidth;StaticLayout text=cachedText;
  float width=innerWidth+dp(replyDock?12:28),height=text.getHeight()+dp(recordingCard?16:8);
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
   // Received captions sit higher so the arrow down to Play has room to be seen.
   float above=Math.max(dp(70),anchor.top-height-dp(own?10:34));
   // Line the caption up with the message's own side: received on the left, yours on the right.
   float cardLeft=own?Math.max(dp(12),Math.min(getWidth()-dp(12),anchor.right)-width)
     :Math.max(dp(12),Math.min(getWidth()-dp(12)-width,anchor.left));
   card.set(cardLeft,above,cardLeft+width,above+height);
  }
  if(recordingCard){
   float recordWidth=Math.min(dp(340),getWidth()-dp(40)),recordHeight=Math.max(dp(112),text.getHeight()+dp(40));
   card.set((getWidth()-recordWidth)/2,(getHeight()-recordHeight)/2,(getWidth()+recordWidth)/2,(getHeight()+recordHeight)/2);
  }
  if(silentOwn&&!actionTarget.isEmpty())connector(c,card,local(actionTarget,origin),red,false);
  else if(hasTarget&&!own&&!listening&&replyDock)overConnector(c,card,visibleAction,actionColor);
  else if(hasTarget&&!own&&!listening)connector(c,card,visibleAction,actionColor,mode.equals("volume"));
  // Cards are drawn after arrows: an arrow can never cover the instruction text.
  float cardCorner=recordingCard?card.height()/2:dp(12);
  paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);paint.setColor(warning?0xFFFFDEDF:0xFFFFD740);paint.setShadowLayer(dp((docked||recordingCard)?10:5),0,dp(3),0x66000000);c.drawRoundRect(card,cardCorner,cardCorner,paint);paint.clearShadowLayer();
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(warning?red:ownGreen);c.drawRoundRect(card,cardCorner,cardCorner,paint);
  paint.setStyle(Paint.Style.FILL);
  float textX=recordingCard?card.centerX()-innerWidth/2f:card.left+dp(replyDock?6:14);
  float textY=card.top+Math.max(0,(card.height()-text.getHeight())/2);
  c.save();c.translate(textX,textY);text.draw(c);c.restore();
  if(!replyMic.isEmpty()&&!captionDock.isEmpty())drawReply(c,origin);
  if(((hasTarget&&!own&&!listening)||(!replyMic.isEmpty()))&&getVisibility()==View.VISIBLE)postInvalidateOnAnimation();
 }
 private void drawReply(Canvas c,int[] origin){
  RectF dock=local(captionDock,origin),mic=local(replyMic,origin);
  String label="વોઇસ મેસેજ કરો છો તો ઝાલો";
  words.setTextSize(dp(GUIDE_TEXT_SIZE));words.setColor(ink);words.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
  int max=Math.max((int)dp(80),(int)(dock.width()-dp(24)));
  fitOneLine(label,max);
  if(replyText==null||replyWidth!=max||replyDensity!=dp(1)||replyTextSize!=words.getTextSize()){
   android.util.Log.i("ArrowCoach","Reply text pixels="+words.measureText(label)+" available="+max);
   int width=Math.min(max,(int)Math.ceil(words.measureText(label))+2);
   replyText=StaticLayout.Builder.obtain(label,0,label.length(),words,width).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).setMaxLines(1).setEllipsize(TextUtils.TruncateAt.END).build();replyWidth=max;replyDensity=dp(1);replyTextSize=words.getTextSize();
  }
  float width=replyText.getWidth()+dp(12),height=replyText.getHeight()+dp(8);
  RectF card=new RectF(dock.left+dp(8),dock.centerY()-height/2,dock.left+dp(8)+width,dock.centerY()+height/2);
  overConnector(c,card,mic,green);
  paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);paint.setColor(0xFFFFD740);paint.setShadowLayer(dp(10),0,dp(3),0x66000000);c.drawRoundRect(card,dp(12),dp(12),paint);paint.clearShadowLayer();
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(ownGreen);c.drawRoundRect(card,dp(12),dp(12),paint);paint.setStyle(Paint.Style.FILL);
  c.save();c.translate(card.left+dp(6),card.top+(height-replyText.getHeight())/2);replyText.draw(c);c.restore();
 }

}
