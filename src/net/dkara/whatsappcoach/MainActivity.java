package net.dkara.whatsappcoach;
import android.app.*;
import android.os.*;
import android.content.*;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
 private static final int PAPER=0xFFF7F8F5,INK=0xFF142C23,GREEN=0xFF086B4D,SECONDARY=0xFF44584E;
 private TextView status;
 private Button start;
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle state){super.onCreate(state);build();installPreviewShortcut();handleIntent(getIntent());}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleIntent(intent);}
 private void handleIntent(Intent intent){
  if(intent.hasExtra("previewScene")){
   int scene=intent.getIntExtra("previewScene",0);intent.removeExtra("previewScene");
   startActivity(new Intent(this,GuidePreviewActivity.class).putExtra("scene",scene));return;
  }
  // Recents is the return path to this app's controls and previews.
  // A launcher icon tap is the one-step start path, even after the app was closed.
  if((intent.getFlags()&Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)!=0)return;
  String mode=intent.hasExtra("guideMode")?intent.getStringExtra("guideMode"):"full";
  intent.removeExtra("guideMode");
  // A normal icon tap is the complete start action. No second tap is needed.
  getWindow().getDecorView().postDelayed(()->startGuide(mode),120);
 }
 private void installPreviewShortcut(){
  try{
   android.content.pm.ShortcutManager shortcuts=getSystemService(android.content.pm.ShortcutManager.class);
   Intent preview=new Intent(this,MainActivity.class).setAction("net.dkara.whatsappcoach.PREVIEW").putExtra("previewScene",0);
   android.content.pm.ShortcutInfo item=new android.content.pm.ShortcutInfo.Builder(this,"see_guide")
    .setShortLabel("See guide").setLongLabel("See guide previews")
    .setIcon(android.graphics.drawable.Icon.createWithResource(this,R.mipmap.guide_icon)).setIntent(preview).build();
   if(shortcuts!=null)shortcuts.setDynamicShortcuts(java.util.Collections.singletonList(item));
  }catch(RuntimeException ignored){ /* Previews also remain on the app's return screen. */ }
 }
 private void build(){
  getWindow().setStatusBarColor(PAPER);getWindow().setNavigationBarColor(PAPER);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(PAPER);
  LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(28),dp(32),dp(28),dp(32));scroll.addView(page);setContentView(scroll);
  TextView title=text(getString(R.string.app_name),28,INK);title.setTypeface(null,Typeface.BOLD);page.addView(title);
  status=text("",18,SECONDARY);page.addView(status);
  page.addView(new View(this),new LinearLayout.LayoutParams(1,dp(48)));
  start=new Button(this);start.setAllCaps(false);start.setTextSize(32);start.setTypeface(null,Typeface.BOLD);start.setTextColor(Color.WHITE);start.setGravity(Gravity.CENTER);start.setPadding(dp(16),dp(24),dp(16),dp(24));
  GradientDrawable face=new GradientDrawable();face.setColor(GREEN);face.setCornerRadius(dp(20));
  GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);mask.setCornerRadius(dp(20));
  start.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x33FFFFFF),face,mask));
  LinearLayout.LayoutParams button=new LinearLayout.LayoutParams(-1,-2);start.setMinimumHeight(dp(152));page.addView(start,button);
  start.setOnClickListener(v->startGuide("full"));
  TextView opens=text("Opens WhatsApp",20,SECONDARY);opens.setGravity(Gravity.CENTER);opens.setPadding(0,dp(16),0,0);page.addView(opens);
  page.addView(new View(this),new LinearLayout.LayoutParams(1,dp(48),1));
  TextView close=text("To stop the guide",22,INK);close.setTypeface(null,Typeface.BOLD);page.addView(close);
  page.addView(text("Swipe this app away\nfrom recent apps.",20,SECONDARY));
  TextView preview=text("See guide",14,SECONDARY);preview.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);preview.setMinHeight(dp(48));preview.setPadding(dp(8),dp(8),0,0);preview.setContentDescription("See guide previews");preview.setOnClickListener(v->startActivity(new Intent(this,GuidePreviewActivity.class)));page.addView(preview,new LinearLayout.LayoutParams(-1,-2));
  updateStatus();
 }
 private TextView text(String value,int size,int color){TextView view=new TextView(this);view.setText(value);view.setTextSize(size);view.setTextColor(color);view.setPadding(0,dp(6),0,dp(6));return view;}
 private boolean enabled(){String value=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);return value!=null&&value.contains(getPackageName()+"/");}
 private void updateStatus(){
  boolean ready=enabled();
  start.setText(ready?"Start guide\nચાલુ કરો":"Set up guide\nચાલુ કરો");
  status.setText(!ready?"One-time setup needed":GuideSessionService.running?"Guide is on":"Help with voice messages");
 }
 private void startGuide(String mode){
  if(!enabled()){startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));return;}
  startForegroundService(new Intent(this,GuideSessionService.class).putExtra("mode",mode));
  Intent intent=getPackageManager().getLaunchIntentForPackage("com.whatsapp");
  if(intent==null)intent=new Intent().setComponent(new ComponentName("com.whatsapp","com.whatsapp.Main"));
  // Open the chat list, rather than returning to the last conversation task.
  intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
  startActivity(intent);
 }
 @Override public void onResume(){super.onResume();if(start!=null)updateStatus();}
}
