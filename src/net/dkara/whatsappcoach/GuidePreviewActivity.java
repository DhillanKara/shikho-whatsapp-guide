package net.dkara.whatsappcoach;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

/** A local catalogue. Never opens a chat, records, plays audio, or sends messages. */
public class GuidePreviewActivity extends Activity {
 private static final int PAPER=0xFFF7F8F5,INK=0xFF142C23,SECONDARY=0xFF44584E;
 private static final String[] TITLES={
  "Received voice note", "Several received notes", "Received note · dark mode", "Several notes · dark mode",
  "Listening · microphone prompt", "Sound is muted", "Reply with a voice note", "Recording", "Locked or paused recording",
  "Your sent messages", "Flat recording · try again", "Your messages · dark mode", "Flat recording · dark mode",
  "Download a voice note", "Text message · no prompt", "Guide paused", "Draft without a bin button", "Microphone unavailable", "Chat list · no prompt"
 };
 private static final String[] DETAILS={
  "The Play button is circled. The arrow points to it.",
  "One box surrounds the latest group. The arrow points to the top Play button.",
  "The caption names the black message in dark mode.",
  "One box surrounds the received group in dark mode.",
  "Both the received-message guide and the microphone instruction stay visible during playback.",
  "The caption points to the phone’s volume controls.",
  "The arrow points to the microphone: hold it and speak.",
  "A rounded “બોલો” alert stays centred while she records.",
  "The red arrow points to the bin so she can discard the draft and try again.",
  "One dark green box surrounds her consecutive messages.",
  "The warning stays above the flat note. The red arrow points to the microphone.",
  "Her messages remain green; their group has a dark green outline.",
  "Only the bad note is outlined red, including in dark mode.",
  "The arrow points to the download control before a note can be played.",
  "No guide appears when the latest message is text.",
  "Pausing hides every guide caption and highlight.",
  "Fallback only: the current guide points to Send if a draft has no bin control.",
  "Fallback only: the current guide shows this caption if the microphone is missing.",
  "The guide stays hidden on the WhatsApp chat list."
 };
 private static final int[] SCENES={0,1,4,5,6,7,8,9,10,13,14,15,16,17,18};
 private int index;
 private TextView counter,title,detail;
 private Button previous,next;
 private Preview preview;
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle saved){
  super.onCreate(saved);index=saved==null?getIntent().getIntExtra("scene",0):saved.getInt("scene",0);index=Math.max(0,Math.min(SCENES.length-1,index));
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().setStatusBarColor(PAPER);getWindow().setNavigationBarColor(PAPER);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setBackgroundColor(PAPER);setContentView(page);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(12),dp(4),dp(16),dp(4));page.addView(header,new LinearLayout.LayoutParams(-1,dp(52)));
  TextView back=label("‹  Back",17,INK);back.setGravity(Gravity.CENTER_VERTICAL);back.setMinHeight(dp(44));back.setPadding(dp(4),0,dp(16),0);back.setOnClickListener(v->finish());header.addView(back);
  TextView heading=label("Guide previews",18,INK);heading.setTypeface(null,Typeface.BOLD);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
  counter=label("",14,SECONDARY);header.addView(counter);
  preview=new Preview(this);LinearLayout.LayoutParams picture=new LinearLayout.LayoutParams(-1,0,1);picture.setMargins(dp(12),dp(4),dp(12),0);page.addView(preview,picture);
  LinearLayout footer=new LinearLayout(this);footer.setOrientation(LinearLayout.VERTICAL);footer.setPadding(dp(20),dp(12),dp(20),dp(8));page.addView(footer);
  title=label("",18,INK);title.setTypeface(null,Typeface.BOLD);footer.addView(title);
  detail=label("",14,SECONDARY);detail.setMinLines(2);detail.setMaxLines(3);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);footer.addView(detail);
  LinearLayout navigation=new LinearLayout(this);navigation.setGravity(Gravity.CENTER_VERTICAL);footer.addView(navigation);
  previous=nav("‹ Previous",()->change(-1));next=nav("Next ›",()->change(1));navigation.addView(previous,new LinearLayout.LayoutParams(-2,dp(44)));
  TextView swipe=label("Swipe to browse",12,SECONDARY);swipe.setGravity(Gravity.CENTER);navigation.addView(swipe,new LinearLayout.LayoutParams(0,-2,1));navigation.addView(next,new LinearLayout.LayoutParams(-2,dp(44)));
  update();
 }
 private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(2),0,dp(2));return t;}
 private Button nav(String s,Runnable click){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(14);b.setTextColor(INK);b.setBackgroundColor(Color.TRANSPARENT);b.setPadding(dp(4),0,dp(4),0);b.setMinimumWidth(0);b.setMinWidth(0);b.setOnClickListener(v->click.run());return b;}
 private void change(int delta){int changed=Math.max(0,Math.min(SCENES.length-1,index+delta));if(changed!=index){index=changed;update();}}
 private void update(){counter.setText((index+1)+" / "+SCENES.length);title.setText(TITLES[SCENES[index]]);detail.setText(DETAILS[SCENES[index]]);previous.setEnabled(index>0);next.setEnabled(index<SCENES.length-1);previous.setAlpha(index>0?1:.35f);next.setAlpha(index<SCENES.length-1?1:.35f);preview.scene=SCENES[index];preview.post(()->preview.render());}
 @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putInt("scene",index);}
 @Override public void onPause(){super.onPause();if(preview!=null)preview.coach.setVisibility(View.GONE);}
 @Override public void onResume(){super.onResume();if(preview!=null){preview.coach.setVisibility(View.VISIBLE);preview.post(()->preview.render());}}

 private final class Preview extends FrameLayout {
  final MockChat chat;
  final CoachCanvas coach;
  int scene;
  float downX,downY;
  Preview(Context context){super(context);setClipChildren(true);setClipToPadding(true);GradientDrawable frame=new GradientDrawable();frame.setColor(0xFFEFEAE2);frame.setCornerRadius(dp(14));setBackground(frame);setClipToOutline(true);chat=new MockChat(context);coach=new CoachCanvas(context);addView(chat,new FrameLayout.LayoutParams(-1,-1));addView(coach,new FrameLayout.LayoutParams(-1,-1));setContentDescription("Guide preview. Swipe left or right to browse examples.");}
  @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);post(()->render());}
  @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e){return true;}
  @Override public boolean onTouchEvent(android.view.MotionEvent e){
   if(e.getAction()==android.view.MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}
   if(e.getAction()==android.view.MotionEvent.ACTION_UP){float x=e.getX()-downX,y=e.getY()-downY;if(Math.abs(x)>dp(36)&&Math.abs(x)>Math.abs(y))change(x<0?1:-1);performClick();return true;}return true;
  }
  @Override public boolean performClick(){super.performClick();return true;}
  Rect screen(RectF r){int[] xy=new int[2];getLocationOnScreen(xy);return new Rect(Math.round(r.left)+xy[0],Math.round(r.top)+xy[1],Math.round(r.right)+xy[0],Math.round(r.bottom)+xy[1]);}
  void render(){
   if(getWidth()<1||getHeight()<1)return;
   chat.configure(scene);chat.invalidate();
   boolean dark=chat.dark,own=chat.own;
   Rect target=new Rect();String mode="",caption="";boolean dock=false;
   if(scene<=3){mode="play";caption=dark?"કાળો મેસેજ બીજાનો છે\nહાંભળો તો ટ્રાયેંગલ દબાવો":"ધોળો મેસેજ બીજાનો છે\nહાંભળો તો ટ્રાયેંગલ દબાવો";target=screen(chat.play(chat.first));dock=true;}
   else if(scene==4){mode="play";caption="ધોળો મેસેજ બીજાનો છે\nહાંભળો તો ટ્રાયેંગલ દબાવો";target=screen(chat.play(chat.first));dock=true;}
   else if(scene==5){mode="volume";caption="અવાજ વધારો ＋";target=screen(new RectF(getWidth()-dp(13),dp(94),getWidth()-dp(3),dp(134)));dock=true;}
   else if(scene==6){mode="reply";caption="વોઇસ મેસેજ કરો છો તો ઝાલો";target=screen(chat.mic);dock=true;}
   else if(scene==7){mode="record";caption="બોલો";target=screen(chat.mic);}
   else if(scene==8){mode="retry";caption="બિન દબાવો";target=screen(chat.bin);}
   else if(scene==9||scene==11){mode="done";caption="લીલો મેસેજ તમારો છે";target=screen(chat.last);dock=true;}
   else if(scene==10||scene==12){mode="silentOwn";caption="મેસેજ હરખું નથી થયું\nફરી કરો";target=screen(chat.last);}
   else if(scene==13){mode="download";caption="આ દબાવો ↓";target=screen(chat.play(chat.last));}
   else if(scene==16){mode="draft";caption="મોકલો";target=screen(chat.mic);}
   else if(scene==17){mode="replyFind";caption="માઇક શોધો";}
   coach.update(target,caption,mode);
   coach.setCaptionDock(dock?screen(chat.composer):new Rect(),dark);
   if(scene<=4||scene==9||scene==11){ArrayList<Rect> group=new ArrayList<>();group.add(screen(chat.first));if(chat.multiple)group.add(screen(chat.last));coach.setMessageGroup(group,own);}
   if(scene<=5||scene==9||scene==11)coach.setReplyMic(screen(chat.mic));
   if(scene==10||scene==12)coach.setActionTarget(screen(chat.mic));
  }
 }

 /** Fictional WhatsApp-like backdrop; only the overlay above is the live renderer. */
 private final class MockChat extends View {
  final Paint p=new Paint(3);
  final RectF first=new RectF(),last=new RectF(),mic=new RectF(),bin=new RectF(),composer=new RectF();
  boolean dark,own,multiple;
  int scene;
  MockChat(Context c){super(c);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
  void configure(int s){
   scene=s;dark=s==2||s==3||s==11||s==12;own=s==9||s==10||s==11||s==12;multiple=s==1||s==3||s==9||s==11;
   float w=getWidth(),h=getHeight(),left=own?w*.20f:dp(12),right=own?w-dp(12):w-dp(48),bottom=h-dp(84);
   last.set(left,bottom-dp(76),right,bottom);first.set(last);if(multiple)first.offset(0,-dp(84));
   mic.set(w-dp(62),h-dp(66),w-dp(10),h-dp(14));bin.set(dp(10),h-dp(64),dp(58),h-dp(16));composer.set(dp(5),h-dp(66),w-dp(70),h-dp(12));
   if(s==8||s==16){last.offset(0,-dp(48));first.set(last);}
  }
  RectF play(RectF box){float left=box.left+dp(own?51:5);return new RectF(left,box.top+dp(4),left+dp(44),box.top+dp(48));}
  void fill(int color){p.setStyle(Paint.Style.FILL);p.setColor(color);p.setStrokeCap(Paint.Cap.BUTT);}
  void text(Canvas c,String value,float x,float y,float size,int color,boolean bold){fill(color);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(dp(size));c.drawText(value,x,y,p);}
  void round(Canvas c,RectF r,int color,float radius){fill(color);c.drawRoundRect(r,dp(radius),dp(radius),p);}
  void triangle(Canvas c,float x,float y,int color){fill(color);Path path=new Path();path.moveTo(x-dp(6),y-dp(10));path.lineTo(x+dp(9),y);path.lineTo(x-dp(6),y+dp(10));path.close();c.drawPath(path,p);}
  void micGlyph(Canvas c,float x,float y,int color){fill(color);c.drawRoundRect(x-dp(4),y-dp(10),x+dp(4),y+dp(3),dp(4),dp(4),p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawArc(x-dp(7),y-dp(5),x+dp(7),y+dp(7),0,180,false,p);c.drawLine(x,y+dp(7),x,y+dp(12),p);c.drawLine(x-dp(4),y+dp(12),x+dp(4),y+dp(12),p);p.setStyle(Paint.Style.FILL);}
  void bubble(Canvas c,RectF b,boolean mine,boolean flat,boolean pause,boolean download){
   int color=mine?(dark?0xFF144D37:0xFFD9FDD3):(dark?0xFF202C33:Color.WHITE),muted=dark?0xFFB0BEC5:0xFF68767C;
   round(c,b,color,12);
   float avatar=mine?b.left+dp(24):b.right-dp(24);fill(dark?0xFF475E67:0xFFD2DFD7);c.drawCircle(avatar,b.top+dp(28),dp(16),p);text(c,mine?"મા":"સ",avatar-dp(7),b.top+dp(34),14,muted,true);
   float controlLeft=b.left+dp(mine?51:5);RectF hit=new RectF(controlLeft,b.top+dp(4),controlLeft+dp(44),b.top+dp(48));float x=hit.centerX(),y=hit.centerY();
   if(download){fill(muted);p.setStrokeWidth(dp(2));p.setStyle(Paint.Style.STROKE);c.drawLine(x,y-dp(9),x,y+dp(6),p);c.drawLine(x-dp(6),y,x,y+dp(7),p);c.drawLine(x+dp(6),y,x,y+dp(7),p);p.setStyle(Paint.Style.FILL);}
   else if(pause){fill(muted);c.drawRect(x-dp(7),y-dp(10),x-dp(2),y+dp(10),p);c.drawRect(x+dp(2),y-dp(10),x+dp(7),y+dp(10),p);}
   else triangle(c,x,y,muted);
   float waveLeft=hit.right+dp(8),waveRight=mine?b.right-dp(13):b.right-dp(48),centre=b.top+dp(27);
   fill(dark?0xFF8A9A9D:0xFFB7C3BF);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(dp(2.5f));
   for(float pos=waveLeft;pos<waveRight;pos+=dp(4)){float n=(pos-waveLeft)/dp(4),height=flat?dp(1):dp(2+Math.abs((float)Math.sin(n*.64))*13*Math.abs((float)Math.sin(n*.17)));c.drawLine(pos,centre-height,pos,centre+height,p);}
   fill(0xFF18A86B);c.drawCircle(waveLeft,centre,dp(5),p);text(c,flat?"0:01":"0:06",waveLeft,b.top+dp(59),16,muted,false);text(c,mine?"12:30  ✓✓":"12:30",b.right-dp(mine?76:100),b.top+dp(64),11,muted,false);
  }
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);configure(scene);float w=getWidth(),h=getHeight();int ink=dark?0xFFE9EDEF:0xFF142C23,muted=dark?0xFF99AAAE:0xFF68767C;
   c.drawColor(dark?0xFF0B141A:0xFFEFEAE2);
   fill(dark?0xFF111B21:Color.WHITE);c.drawRect(0,0,w,dp(60),p);text(c,"‹",dp(12),dp(39),28,ink,false);fill(0xFFB9CFC3);c.drawCircle(dp(53),dp(30),dp(17),p);text(c,"પરિવાર",dp(80),dp(36),20,ink,true);text(c,"12:30",w-dp(50),dp(34),12,muted,false);
   if(scene==18){
    for(int i=0;i<4;i++){float y=dp(95+i*84);fill(0xFFB9CFC3);c.drawCircle(dp(32),y,dp(19),p);text(c,i==0?"પરિવાર":"મેસેજ",dp(64),y,19,ink,true);text(c,"વોઇસ મેસેજ",dp(64),y+dp(23),14,muted,false);}return;
   }
   if(first.top>dp(170)){boolean before=!own;RectF older=new RectF(before?w*.2f:dp(12),dp(78),before?w-dp(12):w-dp(48),dp(154));bubble(c,older,before,false,false,false);}
   if(scene==14){round(c,last,Color.WHITE,12);text(c,"કેમ છો?",last.left+dp(18),last.centerY()+dp(6),20,ink,false);}
   else{if(multiple)bubble(c,first,own,false,false,false);bubble(c,last,own,scene==10||scene==12,scene==4||scene==5,scene==13);}
   fill(dark?0xFF0B141A:0xFFF5F2EB);c.drawRect(0,h-dp(scene==8||scene==16?126:76),w,h,p);
   if(scene==8||scene==16){
    text(c,"0:08",dp(24),h-dp(94),17,muted,false);fill(0xFFB4C1B9);p.setStrokeWidth(dp(3));for(float x=dp(80);x<w-dp(24);x+=dp(5))c.drawLine(x,h-dp(108),x,h-dp(90),p);
    if(scene==8){round(c,bin,dark?0xFF202C33:Color.WHITE,24);fill(0xFFCF2831);p.setStrokeWidth(dp(2));p.setStyle(Paint.Style.STROKE);c.drawRect(bin.centerX()-dp(6),bin.centerY()-dp(5),bin.centerX()+dp(6),bin.centerY()+dp(9),p);c.drawLine(bin.centerX()-dp(9),bin.centerY()-dp(9),bin.centerX()+dp(9),bin.centerY()-dp(9),p);round(c,new RectF(dp(68),bin.top,w-dp(76),bin.bottom),dark?0xFF144D37:0xFFD9FDD3,24);text(c,"Resume",dp(90),bin.centerY()+dp(6),16,ink,false);}
   }else{
    round(c,composer,dark?0xFF202C33:Color.WHITE,26);
    if(scene==7){text(c,"0:04",dp(24),h-dp(33),18,0xFFCF2831,true);text(c,"રદ કરવા સરકાવો",dp(83),h-dp(33),14,muted,false);}
    else{text(c,"મેસેજ લખો",dp(18),h-dp(33),17,muted,false);text(c,"+",composer.right-dp(22),h-dp(32),22,muted,false);}
   }
   if(scene!=17){round(c,mic,0xFF18A86B,27);if(scene==8||scene==16)triangle(c,mic.centerX(),mic.centerY(),Color.WHITE);else micGlyph(c,mic.centerX(),mic.centerY(),Color.WHITE);}
   if(scene==5){round(c,new RectF(w-dp(18),dp(80),w-dp(4),dp(155)),dark?0xFF475E67:0xFFD1D9D5,7);text(c,"+",w-dp(19),dp(75),20,ink,true);}
  }
 }
}
