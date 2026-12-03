package net.dkara.whatsappcoach;

import android.accessibilityservice.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.util.*;

public class CoachService extends AccessibilityService {
 public static CoachService live;
 private final Handler handler=new Handler();
 private HandlerThread readerThread;
 private Handler reader;
 private boolean scanBusy=false;
 private SnapshotTree drawingTree;
 private static final class SnapshotTree {
  final ArrayList<AccessibilityNodeInfo> nodes=new ArrayList<>();
  final HashMap<AccessibilityNodeInfo,AccessibilityNodeInfo> parents=new HashMap<>();
  final HashMap<AccessibilityNodeInfo,ArrayList<AccessibilityNodeInfo>> children=new HashMap<>();
 }
 private AccessibilityNodeInfo cachedParent(AccessibilityNodeInfo n){AccessibilityNodeInfo p=drawingTree==null?null:drawingTree.parents.get(n);return p==null?null:AccessibilityNodeInfo.obtain(p);}
 private int cachedChildCount(AccessibilityNodeInfo n){ArrayList<AccessibilityNodeInfo> c=drawingTree==null?null:drawingTree.children.get(n);return c==null?0:c.size();}
 private AccessibilityNodeInfo cachedChild(AccessibilityNodeInfo n,int i){ArrayList<AccessibilityNodeInfo> c=drawingTree==null?null:drawingTree.children.get(n);return c==null||i>=c.size()?null:AccessibilityNodeInfo.obtain(c.get(i));}
 private int scanGeneration=0;
 private WindowManager wm;
 private CoachCanvas canvas;
 private WaveformProbe waveform;
 private ChatThemeProbe theme;
 private PlayedProbe played;
 private ArrayList<Rect> currentGroup=new ArrayList<>();
 private String lastWaveDebug="";
 private LinearLayout toolbar;
 private final Rect composerDock=new Rect();
 private AccessibilityNodeInfo attachButton,cameraButton;
 private long idleComposerSince=0;
 private Button retryButton;
 private boolean retryRequested=false,hadDraft=false;
 private int draftOutgoingBaseline=0;
 private WindowManager.LayoutParams toolbarParams;
 private boolean active=false,paused=false,refreshPending=false;
 private String mode="full",lastCue="",conversation="";
 private Rect target=new Rect(),lastMic=new Rect(),lastPlay=new Rect();
 private boolean playbackSeen=false,listened=false,recordingSeen=false,recording=false;
 private long recordStart=0,holdEventUntil=0,lastPlaybackAt=0,completeUntil=0;
 private String playingKey="";
 private int previousOutgoing=0,recordBaseline=0;
 private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private final Runnable poll=new Runnable(){public void run(){if(!active)return;inspect();if(active)handler.postDelayed(this,120);}};
 @Override protected void onServiceConnected(){
  readerThread=new HandlerThread("WhatsApp screen reader");readerThread.start();reader=new Handler(readerThread.getLooper());
  live=this;waveform=new WaveformProbe(this,()->{if(active)handler.post(()->inspect());});theme=new ChatThemeProbe(this);played=new PlayedProbe(this,()->{if(active)handler.post(()->inspect());});wm=(WindowManager)getSystemService(WINDOW_SERVICE);
  active=GuideSessionService.running;mode=GuideSessionService.mode;
  if(active)handler.post(poll);android.util.Log.i("ArrowCoach","Service connected");
 }
 public void startGuide(String m){if(!GuideSessionService.running)return;mode=m;active=true;paused=false;resetConversation();handler.removeCallbacks(poll);handler.post(poll);}
 public void stopGuide(){endSessionOverlay();stopService(new Intent(this,GuideSessionService.class));}
 public void endSessionOverlay(){scanGeneration++;scanBusy=false;if(reader!=null)reader.removeCallbacksAndMessages(null);if(waveform!=null)waveform.reset();if(theme!=null)theme.reset();if(played!=null)played.reset();active=false;refreshPending=false;handler.removeCallbacksAndMessages(null);hide();}
 private void resetConversation(){if(waveform!=null)waveform.reset();if(theme!=null)theme.reset();if(played!=null)played.reset();currentGroup.clear();idleComposerSince=0;conversation="";lastCue="";listened=false;recordingSeen=false;playbackSeen=false;recording=false;lastMic.setEmpty();lastPlay.setEmpty();completeUntil=0;retryRequested=false;hadDraft=false;}
 @Override public void onAccessibilityEvent(AccessibilityEvent event){
  if(!active)return;
  int type=event.getEventType();
  if(!paused&&type==AccessibilityEvent.TYPE_VIEW_LONG_CLICKED){
   AccessibilityNodeInfo source=event.getSource();
   if(source!=null){try{if(id(source).equals("voice_note_btn")){holdEventUntil=SystemClock.uptimeMillis()+200;showRecording(SystemClock.uptimeMillis());}}finally{source.recycle();}}
  }
  if(!refreshPending){refreshPending=true;handler.post(()->{refreshPending=false;inspect();});}
 }
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){scanGeneration++;active=false;if(readerThread!=null)readerThread.quitSafely();handler.removeCallbacksAndMessages(null);hide();live=null;super.onDestroy();}
 private void showRecording(long now){
  if(paused)return;
  if(!recording){recordStart=now;recordingSeen=true;recordBaseline=previousOutgoing;if(waveform!=null)waveform.reset();if(played!=null)played.reset();}
  recording=true;idleComposerSince=0;clearComposerDock();show();canvas.setVisibility(View.VISIBLE);
  if(toolbar!=null)toolbar.setVisibility(View.GONE);
  cue("record",lastMic,"બોલો");canvas.recordSeconds=(int)((now-recordStart)/1000);canvas.invalidate();
 }
 private String id(AccessibilityNodeInfo n){String s=n.getViewIdResourceName();return s==null?"":s.substring(s.indexOf(':')+1).replace("id/","");}
 private String describe(AccessibilityNodeInfo n){return String.valueOf(n.getContentDescription()).toLowerCase(Locale.ROOT);}
 private String text(AccessibilityNodeInfo n){return n.getText()==null?"":n.getText().toString();}
 private SnapshotTree flatten(AccessibilityNodeInfo root){SnapshotTree tree=new SnapshotTree();walk(root,null,tree,0);return tree;}
 private void walk(AccessibilityNodeInfo node,AccessibilityNodeInfo parent,SnapshotTree tree,int depth){
  if(node==null)return;
  if(depth>45||tree.nodes.size()>2200){node.recycle();return;}
  tree.nodes.add(node);if(parent!=null)tree.parents.put(node,parent);
  ArrayList<AccessibilityNodeInfo> kids=new ArrayList<>();tree.children.put(node,kids);
  for(int i=0;i<node.getChildCount();i++){
   AccessibilityNodeInfo child=node.getChild(i);if(child==null)continue;
   if(depth>=45||tree.nodes.size()>2200){child.recycle();continue;}
   kids.add(child);walk(child,node,tree,depth+1);
  }
 }
 private AccessibilityNodeInfo find(ArrayList<AccessibilityNodeInfo> nodes,String key){for(AccessibilityNodeInfo n:nodes)if(n.isVisibleToUser()&&id(n).equals(key))return n;return null;}
 private Rect bounds(AccessibilityNodeInfo n){Rect r=new Rect();if(n!=null)n.getBoundsInScreen(r);return r;}
 private boolean valid(Rect r){return r.width()>0&&r.height()>0;}
 private AccessibilityNodeInfo whatsAppRoot(){
  AccessibilityNodeInfo root=getRootInActiveWindow();
  if(root!=null&&root.getPackageName()!=null&&"com.whatsapp".contentEquals(root.getPackageName()))return root;
  if(root!=null)root.recycle();
  for(AccessibilityWindowInfo w:getWindows())if(w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION&&(w.isFocused()||w.isActive())){AccessibilityNodeInfo r=w.getRoot();if(r!=null&&r.getPackageName()!=null&&"com.whatsapp".contentEquals(r.getPackageName()))return r;if(r!=null)r.recycle();}
  return null;
 }
 private boolean hasVisibleId(AccessibilityNodeInfo root,String name){
  java.util.List<AccessibilityNodeInfo> hits=root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/"+name);
  boolean visible=false;for(AccessibilityNodeInfo n:hits){if(n.isVisibleToUser())visible=true;n.recycle();}return visible;
 }
 private boolean recordingComposer(AccessibilityNodeInfo root){
  // These controls exist during recording. Draft playback must keep its bin cue.
  if(hasVisibleId(root,"voice_note_draft_layout_v2")||hasVisibleId(root,"draft_send_v2"))return false;
  return hasVisibleId(root,"voice_note_elapsed_time")||hasVisibleId(root,"voice_note_time")||hasVisibleId(root,"recording_timer");
 }
 private void recycleSnapshot(AccessibilityNodeInfo root,ArrayList<AccessibilityNodeInfo> nodes){
  if(nodes!=null)for(AccessibilityNodeInfo n:nodes)if(n!=root)n.recycle();if(root!=null)root.recycle();
 }
 private void inspect(){
  if(!active||scanBusy||reader==null)return;
  if(paused){hideInstruction();return;}
  scanBusy=true;final int token=scanGeneration;
  reader.post(()->{
   long began=SystemClock.uptimeMillis();AccessibilityNodeInfo root=null;SnapshotTree tree=null;boolean recordingNow=false;
   try{
    root=whatsAppRoot();
    if(root!=null){recordingNow=recordingComposer(root);if(!recordingNow)tree=flatten(root);}
   }catch(Exception error){android.util.Log.w("ArrowCoach","Screen read unavailable: "+error.getClass().getSimpleName());}
   final AccessibilityNodeInfo snapshotRoot=root;final SnapshotTree snapshot=tree;final boolean fastRecord=recordingNow;
   final long readMs=SystemClock.uptimeMillis()-began;
   handler.post(()->{
    try{
     if(token!=scanGeneration||!active)return;
     if(paused){hideInstruction();return;}
     if(snapshotRoot==null){hide();return;}
     show();
     if(fastRecord){showRecording(SystemClock.uptimeMillis());return;}
     if(snapshot!=null){drawingTree=snapshot;process(snapshot.nodes);}
    }catch(Exception error){android.util.Log.w("ArrowCoach","Inspection unavailable: "+error.getClass().getSimpleName());}
    finally{
     drawingTree=null;recycleSnapshot(snapshotRoot,snapshot==null?null:snapshot.nodes);
     if(token==scanGeneration)scanBusy=false;
     if(readMs>250)android.util.Log.i("ArrowCoach","Screen read ms="+readMs);
    }
   });
  });
 }
 private void process(ArrayList<AccessibilityNodeInfo> nodes){
  currentGroup.clear();
  long now=SystemClock.uptimeMillis();
  int outgoingNow=0;Rect newestOutgoing=new Rect();int pane=0;
  AccessibilityNodeInfo inputBounds=find(nodes,"text_entry_layout");if(inputBounds!=null)pane=bounds(inputBounds).left;
  AccessibilityNodeInfo mic=find(nodes,"voice_note_btn"),entry=find(nodes,"entry"),send=find(nodes,"send"),draftSend=find(nodes,"draft_send_v2");
  boolean inChat=find(nodes,"conversation_contact")!=null||entry!=null||mic!=null||draftSend!=null||find(nodes,"voice_note_draft_layout_v2")!=null;
  if(!inChat){clearComposerDock();idleComposerSince=0;resetOnChatList();canvas.update(new Rect(),"","");if(toolbar!=null)toolbar.setVisibility(View.GONE);showChatList(nodes);return;}
  hideFabBlock();canvas.setUnread(null);
  if(toolbar!=null)toolbar.setVisibility(View.VISIBLE);
  AccessibilityNodeInfo title=find(nodes,"conversation_contact_name");if(title==null)title=find(nodes,"conversation_contact_name_text");
  String current=title==null?"":text(title);
  if(!current.isEmpty()&&!conversation.equals(current)){resetConversation();conversation=current;}
  if(mic!=null)lastMic=bounds(mic);
  boolean draft=draftSend!=null||find(nodes,"voice_note_draft_layout_v2")!=null;
  AccessibilityNodeInfo bin=find(nodes,"voice_note_cancel_btn_v2");
  if(bin==null)bin=find(nodes,"voice_note_cancel_btn");
  // The taught gesture is hold-to-talk. A locked/paused draft is a recovery state.
  if(draft&&bin!=null)retryRequested=true;
  if(retryButton!=null)retryButton.setVisibility(draft&&bin!=null?View.VISIBLE:View.GONE);
  boolean recordingUi=false;
  for(AccessibilityNodeInfo n:nodes){if(!n.isVisibleToUser())continue;String name=id(n),label=(text(n)+" "+describe(n)).toLowerCase(Locale.ROOT);
   if(name.contains("recording")||name.equals("voice_note_elapsed_time")||name.equals("voice_note_time")||label.contains("slide to cancel")&&!name.equals("voice_note_btn")||text(n).contains("રદ કરવા માટે સરકાવો"))recordingUi=true;
  }
  if(!draft&&mic==null&&(recordingSeen||now<holdEventUntil))recordingUi=true;
  if(now<holdEventUntil&&!draft)recordingUi=true;
  if(recordingUi&&!draft){showRecording(now);return;}
  for(AccessibilityNodeInfo node:nodes)if(node.isVisibleToUser()&&id(node).equals("control_btn")){AccessibilityNodeInfo parent=cachedParent(node);if(parent!=null){Rect r=bounds(parent);if(r.left-pane>=dp(80)){outgoingNow++;if(r.bottom>newestOutgoing.bottom)newestOutgoing.set(messageBubbleBounds(node));}parent.recycle();}}
  if(hadDraft&&!draft&&mic!=null){
   hadDraft=false;retryRequested=false;recording=false;recordingSeen=false;listened=true;lastCue="";
   if(outgoingNow>draftOutgoingBaseline){completeUntil=now+6500;}else completeUntil=0;
  }
  if(draft){
   idleComposerSince=0;clearComposerDock();
   if(waveform!=null)waveform.reset();
   if(!hadDraft){
    hadDraft=true;draftOutgoingBaseline=outgoingNow;
   }
   recording=false;recordingSeen=true;
   if(retryRequested&&bin!=null){cue("retry",bounds(bin),"બિન દબાવો");return;}
   Rect r=bounds(draftSend);if(!valid(r))r=bounds(find(nodes,"voice_note_draft_playback_btn_v2"));cue("draft",r,"મોકલો");return;
  }
  // Never infer ownership from the message history while the composer is changing.
  boolean idleComposer=entry!=null&&entry.isEnabled()&&((mic!=null&&mic.isEnabled())||send!=null);
  if(!idleComposer){idleComposerSince=0;clearComposerDock();hideInstruction();return;}
  attachButton=find(nodes,"input_attach_button");cameraButton=find(nodes,"camera_btn");
  updateComposerDock(inputBounds,mic,send);
  if(idleComposerSince==0)idleComposerSince=now;
  if(now-idleComposerSince<650){hideInstruction();return;}
  if(recording){recording=false;if(outgoingNow>recordBaseline){completeUntil=now+6500;listened=true;}else{recordingSeen=false;listened=true;lastCue="";}}
  previousOutgoing=outgoingNow;
  AccessibilityNodeInfo playing=null;
  for(AccessibilityNodeInfo n:nodes){
   if(!n.isVisibleToUser())continue;String name=id(n),label=describe(n);
   if((name.equals("control_btn")||name.equals("voice_note_play")||name.equals("voice_note_play_btn")||name.equals("audio_play")||name.equals("audio_play_btn"))&&(label.contains("pause")||label.contains("રોકો")||label.contains("થોભાવો"))){playing=n;break;}
  }
  if(playing!=null){
   playbackSeen=true;lastPlaybackAt=now;playingKey=bounds(playing).toShortString();
   // Playback does not remove the current guide. Its overlays are touch-through.
   // Recording, drafts, leaving the chat, and stopping the session still take precedence.
   if(!lastCue.isEmpty()){
    canvas.setVisibility(View.VISIBLE);
    if((lastCue.equals("play")||lastCue.equals("receivedDone")||lastCue.equals("done")||lastCue.equals("silentOwn"))&&valid(lastMic))canvas.setReplyMic(lastMic);
    if(!composerDock.isEmpty())canvas.setCaptionDock(composerDock,theme!=null&&theme.isDark());
    return;
   }
  }
  Rect latestRow=latestMessageBounds(nodes);
  boolean ownLatest=valid(newestOutgoing)&&latestRow.contains(newestOutgoing);
  int waveformState=ownLatest?latestWaveformState(nodes,latestRow):WaveformProbe.UNKNOWN;
  if(waveformState==WaveformProbe.PENDING){showReply();return;}
  if(waveformState==WaveformProbe.FLAT){
   cue("silentOwn",latestVoiceBubble(nodes,latestRow),"મેસેજ હરખું નથી થયું\nફરી કરો");if(valid(lastMic))canvas.setActionTarget(lastMic);return;
  }
  currentGroup=consecutiveMessageBounds(nodes,latestRow,ownLatest);
  if(!ownLatest)inspectIncomingTheme(nodes,latestRow);
  if(valid(newestOutgoing)&&latestRow.contains(newestOutgoing)){
   listened=false;recordingSeen=false;playbackSeen=false;
   cue("done",newestOutgoing,"લીલો મેસેજ તમારો છે");return;
  }
  if(mode.equals("reply")){showReply();return;}
  AccessibilityNodeInfo chosen=null,download=null;
  int bestY=Integer.MAX_VALUE;int paneLeft=0;
  ArrayList<AccessibilityNodeInfo> incomingNotes=new ArrayList<>();
  boolean latestHasVoice=false;
  for(AccessibilityNodeInfo n:nodes)if(n.isVisibleToUser()&&id(n).equals("control_btn")&&latestRow.contains(bounds(n))){latestHasVoice=true;break;}
  AccessibilityNodeInfo input=find(nodes,"text_entry_layout");if(input!=null)paneLeft=bounds(input).left;
  for(AccessibilityNodeInfo n:nodes){
   if(!n.isVisibleToUser())continue;String name=id(n),label=describe(n);
   if(name.equals("control_btn")||name.equals("voice_note_play")||name.equals("voice_note_play_btn")||name.equals("audio_play")||name.equals("audio_play_btn")){
    Rect r=bounds(n);AccessibilityNodeInfo parent=cachedParent(n);Rect player=parent==null?r:bounds(parent);if(parent!=null)parent.recycle();
    // Incoming audio starts at the chat pane's left margin. Outgoing notes are right-aligned.
    boolean incoming=player.left-paneLeft<dp(80);
    if(incoming&&latestHasVoice&&inCurrentGroup(r))incomingNotes.add(n);
   }
   if((name.contains("download")||label.contains("download voice")||label.contains("વોઇસ")&&label.contains("ડાઉનલોડ"))&&bounds(n).left-paneLeft<dp(110)&&latestRow.contains(bounds(n)))download=n;
  }
  boolean allPlayed=false;
  if(!incomingNotes.isEmpty()&&played!=null){
   incomingNotes.sort((a,b)->Integer.compare(bounds(a).top,bounds(b).top));
   ArrayList<Rect> indicators=new ArrayList<>();StringBuilder identity=new StringBuilder(conversation);
   for(AccessibilityNodeInfo note:incomingNotes){
    Rect button=bounds(note),bubble=messageBubbleBounds(note),indicator=new Rect(button.right+dp(2),button.centerY()-dp(10),button.right+dp(28),button.centerY()+dp(10));
    for(AccessibilityNodeInfo n:nodes)if((id(n).equals("audio_seekbar")||id(n).equals("audio_visualizer"))&&bubble.contains(bounds(n))){Rect seek=bounds(n);indicator.set(seek.left,seek.centerY()-dp(10),seek.right,seek.centerY()+dp(10));break;}
    indicators.add(indicator);identity.append('|').append(bubble.toShortString());
    for(AccessibilityNodeInfo n:nodes)if(bubble.contains(bounds(n))&&(id(n).equals("date")||id(n).equals("description")))identity.append(':').append(text(n));
   }
   int windowId=incomingNotes.get(0).getWindowId();Rect frame=new Rect();for(AccessibilityWindowInfo w:getWindows())if(w.getId()==windowId){w.getBoundsInScreen(frame);break;}
   int[] states=played.inspect(identity.toString(),windowId,frame,indicators);allPlayed=true;
   for(int i=0;i<states.length;i++){
    if(states[i]!=PlayedProbe.PLAYED)allPlayed=false;
    if(states[i]==PlayedProbe.UNKNOWN){showReply();return;}
    if((states[i]==PlayedProbe.UNPLAYED||states[i]==PlayedProbe.RESUME)&&chosen==null)chosen=incomingNotes.get(i);
   }
  }
  if(playbackSeen){listened=true;playbackSeen=false;}
  if(allPlayed&&!incomingNotes.isEmpty()){lastPlay=bounds(incomingNotes.get(0));cue("receivedDone",lastPlay,receivedCaption());return;}
  if(listened&&incomingNotes.isEmpty()){showReply();return;}
  if(chosen!=null){lastPlay=bounds(chosen);cue("play",lastPlay,receivedCaption());return;}
  if(download!=null){cue("download",bounds(download),"આ દબાવો ↓");return;}
  if(mic!=null&&mic.isEnabled())showReply();else hideInstruction();
 }
 private void updateComposerDock(AccessibilityNodeInfo input,AccessibilityNodeInfo mic,AccessibilityNodeInfo send){
  composerDock.setEmpty();if(input==null)return;
  composerDock.set(bounds(input));
  if(mic!=null)composerDock.right=bounds(mic).left-dp(6);
  // Keep the paperclip and camera visible: the caption only uses the typing area.
  for(AccessibilityNodeInfo button:new AccessibilityNodeInfo[]{attachButton,cameraButton}){
   if(button==null)continue;Rect r=bounds(button);
   if(valid(r)&&r.left>composerDock.left)composerDock.right=Math.min(composerDock.right,r.left-dp(4));
  }
  if(!valid(composerDock))composerDock.setEmpty();
 }
 private void clearComposerDock(){composerDock.setEmpty();}
 private boolean inCurrentGroup(Rect target){for(Rect bubble:currentGroup)if(bubble.contains(target))return true;return false;}
 private void inspectIncomingTheme(ArrayList<AccessibilityNodeInfo> nodes,Rect row){
  if(theme==null||!valid(row))return;
  for(AccessibilityNodeInfo n:nodes)if(n.isVisibleToUser()&&id(n).equals("control_btn")&&row.contains(bounds(n))){
   int windowId=n.getWindowId();Rect frame=new Rect();
   for(AccessibilityWindowInfo w:getWindows())if(w.getId()==windowId){w.getBoundsInScreen(frame);break;}
   theme.inspect(windowId,frame,messageBubbleBounds(n));return;
  }
 }
 private ArrayList<Rect> consecutiveMessageBounds(ArrayList<AccessibilityNodeInfo> nodes,Rect latest,boolean own){
  ArrayList<Rect> group=new ArrayList<>();if(!valid(latest))return group;
  for(AccessibilityNodeInfo list:nodes){
   if(!list.isVisibleToUser()||!id(list).equals("list"))continue;
   Rect pane=bounds(list);boolean started=false;
   for(int i=cachedChildCount(list)-1;i>=0;i--){
    AccessibilityNodeInfo row=cachedChild(list,i);if(row==null)continue;
    Rect rowBox=bounds(row);String rowName=id(row);boolean visible=row.isVisibleToUser();row.recycle();
    if(!visible||!valid(rowBox)||rowBox.top>=latest.bottom)continue;
    Rect bubble=new Rect();boolean status=false,dividerAbove=false;
    for(AccessibilityNodeInfo n:nodes){
     Rect box=bounds(n);if(!n.isVisibleToUser()||!rowBox.contains(box))continue;
     if(id(n).equals("main_layout")&&box.width()>bubble.width())bubble.set(box);
     if(id(n).equals("status"))status=true;
     if(MessageGroupRules.isDivider(id(n)))dividerAbove=true;
    }
    // Dividers and informational rows separate runs of messages.
    if(!MessageGroupRules.isMessage(rowName)||!valid(bubble)){if(started)break;continue;}
    boolean rowOwn=status||(bubble.left-pane.left>dp(28)&&pane.right-bubble.right<=dp(24));
    if(rowOwn!=own)break;
    started=true;group.add(0,bubble);
    if(dividerAbove)break; // Include this day’s first message, then stop at its header.
   }
   break;
  }
  return group;
 }
 private void hideInstruction(){hideFabBlock();if(canvas!=null)canvas.setUnread(null);lastCue="";canvas.update(new Rect(),"","");canvas.setVisibility(View.GONE);if(toolbar!=null)toolbar.setVisibility(View.GONE);}
 private Rect latestVoiceBubble(ArrayList<AccessibilityNodeInfo> nodes,Rect row){
  for(AccessibilityNodeInfo n:nodes)if(n.isVisibleToUser()&&id(n).equals("control_btn")&&row.contains(bounds(n)))return messageBubbleBounds(n);
  return row;
 }
 private int latestWaveformState(ArrayList<AccessibilityNodeInfo> nodes,Rect row){
  if(!valid(row)||waveform==null)return WaveformProbe.UNKNOWN;
  Rect wave=new Rect(),seekbar=new Rect();int seconds=-1,windowId=-1;String time="";boolean control=false;
  for(AccessibilityNodeInfo n:nodes){
   if(!row.contains(bounds(n)))continue;
   String name=id(n);
   if(!n.isVisibleToUser()&&!name.equals("audio_visualizer"))continue;
   if(name.equals("control_btn")){
    String label=describe(n);if(label.contains("pause")||label.contains("રોકો")||label.contains("થોભાવો"))return WaveformProbe.UNKNOWN;
    control=true;
   }
   if(name.equals("audio_visualizer")){wave=bounds(n);windowId=n.getWindowId();}
   if(name.equals("audio_seekbar")){seekbar=bounds(n);windowId=n.getWindowId();}
   if(name.equals("description")){int duration=draftSeconds(text(n));if(duration>=0)seconds=duration;}
   if(name.equals("date"))time=text(n);
  }
  if(!valid(wave)&&valid(seekbar)){wave.set(seekbar);wave.inset(0,Math.round(wave.height()*.28f));}
  String debug="control="+control+" wave="+wave.toShortString()+" seconds="+seconds+" window="+windowId;
  if(!debug.equals(lastWaveDebug)){lastWaveDebug=debug;android.util.Log.i("ArrowCoach","Waveform target "+debug);}
  if(!control)return WaveformProbe.UNKNOWN;
  if(!valid(wave)||seconds<0)return WaveformProbe.PENDING;
  Rect window=new Rect();
  for(AccessibilityWindowInfo w:getWindows())if(w.getId()==windowId){w.getBoundsInScreen(window);break;}
  if(!valid(window)){android.util.Log.w("ArrowCoach","Waveform window bounds missing");return WaveformProbe.UNKNOWN;}
  String key=conversation+"|"+time+"|"+seconds+"|"+wave.toShortString()+"|"+windowId;
  return waveform.inspect(key,windowId,window,wave,seconds);
 }
 private Rect messageBubbleBounds(AccessibilityNodeInfo control){
  Rect result=bounds(control);
  AccessibilityNodeInfo node=cachedParent(control);
  for(int depth=0;node!=null&&depth<12;depth++){
   String name=id(node);Rect r=bounds(node);
   if(name.equals("main_layout")){result.set(r);node.recycle();return result;}
   if(name.startsWith("conversation_row_")&&!name.equals("conversation_row_audio_player_view")){node.recycle();return result;}
   if(valid(r))result.set(r);
   AccessibilityNodeInfo parent=cachedParent(node);node.recycle();node=parent;
  }
  if(node!=null)node.recycle();return result;
 }
 private Rect latestMessageBounds(ArrayList<AccessibilityNodeInfo> nodes){
  Rect latest=new Rect();
  // Only the final visible message at the end of the conversation may get Play guidance.
  // If more history lies below the viewport, the actual final message is not visible.
  for(AccessibilityNodeInfo n:nodes){
   if(!n.isVisibleToUser())continue;
   String name=id(n);
   if(name.contains("scroll_to_bottom")||name.equals("scroll_bottom"))return new Rect();
  }
  for(AccessibilityNodeInfo list:nodes){
   if(!list.isVisibleToUser()||!id(list).equals("list"))continue;
   for(int i=0;i<cachedChildCount(list);i++){
    AccessibilityNodeInfo row=cachedChild(list,i);if(row==null)continue;
    try{Rect r=bounds(row);if(row.isVisibleToUser()&&valid(r)&&r.bottom>latest.bottom)latest.set(r);}finally{row.recycle();}
   }
   return latest;
  }
  return latest;
 }
 private int draftSeconds(String value){
  StringBuilder clean=new StringBuilder();
  for(char c:value.toCharArray()){int digit=Character.digit(c,10);if(digit>=0)clean.append(digit);else if(c==':')clean.append(':');}
  try{String[] parts=clean.toString().split(":");if(parts.length==2)return Integer.parseInt(parts[0])*60+Integer.parseInt(parts[1]);}catch(Exception ignored){}return -1;
 }
 /** WhatsApp's chat list: outline unread chats in red, and cover the New chat (+) button so it isn't pressed by accident. */
 private void showChatList(ArrayList<AccessibilityNodeInfo> nodes){
  boolean chatList=find(nodes,"conversations_row_contact_name")!=null;
  ArrayList<Rect> unread=new ArrayList<>();
  if(chatList){
   ArrayList<Rect> rows=new ArrayList<>(),badges=new ArrayList<>();
   for(AccessibilityNodeInfo n:nodes){
    if(!n.isVisibleToUser())continue;String key=id(n);
    if(key.equals("contact_row_container"))rows.add(bounds(n));
    CharSequence d=n.getContentDescription();
    if(key.equals("conversations_row_message_count")||(d!=null&&d.toString().toLowerCase().contains("unread message")))badges.add(bounds(n));
   }
   for(Rect row:rows)for(Rect b:badges)if(row.contains(b.centerX(),b.centerY())){unread.add(row);break;}
  }
  canvas.setUnread(unread);canvas.setVisibility(unread.isEmpty()?View.GONE:View.VISIBLE);
  AccessibilityNodeInfo fab=chatList?find(nodes,"fab"):null;
  int paneLeft=Integer.MAX_VALUE;for(AccessibilityNodeInfo n:nodes)if(n.isVisibleToUser()&&id(n).equals("contact_row_container"))paneLeft=Math.min(paneLeft,bounds(n).left);
  if(paneLeft==Integer.MAX_VALUE)paneLeft=0;
  if(fab!=null&&valid(bounds(fab)))showFabBlock(bounds(fab),paneLeft);else hideFabBlock();
 }
 private TextView fabBlock;
 /** Full-width yellow strip across the chat list at the New chat button's height. */
 private void showFabBlock(Rect fab,int paneLeft){
  int pad=dp(6),x=paneLeft+dp(8),width=Math.max(fab.width()+2*pad,fab.right+pad-x),height=fab.height()+2*pad,y=fab.top-pad;
  if(fabBlock==null){
   fabBlock=new TextView(this);fabBlock.setText("કોને બોલુ છે?");fabBlock.setTextColor(0xFF222A23);fabBlock.setTypeface(null,android.graphics.Typeface.BOLD);
   fabBlock.setGravity(Gravity.CENTER);fabBlock.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,28);fabBlock.setPadding(dp(8),0,dp(8),0);
   GradientDrawable bg=new GradientDrawable();bg.setColor(0xFFFFD740);bg.setCornerRadius(dp(16));fabBlock.setBackground(bg);fabBlock.setElevation(dp(5));
   // Touchable on purpose: it swallows taps so the New chat button underneath can't be pressed.
   fabBlock.setOnClickListener(v->{});fabBlock.setContentDescription("કોને બોલુ છે?");
   WindowManager.LayoutParams p=new WindowManager.LayoutParams(width,height,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
   p.gravity=Gravity.TOP|Gravity.LEFT;p.x=x;p.y=y;p.setTitle("New chat cover");
   try{wm.addView(fabBlock,p);}catch(Exception e){fabBlock=null;}
   return;
  }
  WindowManager.LayoutParams p=(WindowManager.LayoutParams)fabBlock.getLayoutParams();
  if(p.x!=x||p.y!=y||p.width!=width||p.height!=height){p.x=x;p.y=y;p.width=width;p.height=height;try{wm.updateViewLayout(fabBlock,p);}catch(Exception ignored){}}
  fabBlock.setVisibility(View.VISIBLE);
 }
 private void hideFabBlock(){if(fabBlock!=null){try{wm.removeView(fabBlock);}catch(Exception ignored){}fabBlock=null;}}
 private void resetOnChatList(){if(!conversation.isEmpty()||listened||recordingSeen){resetConversation();}}
 private String receivedCaption(){return (theme!=null&&theme.isDark()?"કાળો મેસેજ બીજાનો છે":"ધોળો મેસેજ બીજાનો છે")+"\nહાંભળો તો ટ્રાયેંગલ દબાવો";}
 private void showReply(){if(valid(lastMic))cue("reply",lastMic,"વોઇસ મેસેજ કરો છો તો ઝાલો");else cue("replyFind",new Rect(),"માઇક શોધો");}
 private void cue(String key,Rect rect,String label){
  boolean changed=!key.equals(lastCue);lastCue=key;target.set(rect);canvas.update(rect,label,key);canvas.setVisibility(View.VISIBLE);
  boolean dock=(key.equals("play")||key.equals("done")||key.equals("receivedDone")||key.equals("listening")||key.equals("volume")||key.equals("reply")||key.equals("silentOwn"))&&!composerDock.isEmpty();
  canvas.setCaptionDock(dock?composerDock:new Rect(),theme!=null&&theme.isDark());
  if(key.equals("done")||key.equals("receivedDone")||key.equals("play")||key.equals("listening"))canvas.setMessageGroup(currentGroup,key.equals("done"));
  if((key.equals("done")||key.equals("receivedDone")||key.equals("play")||key.equals("volume")||key.equals("silentOwn"))&&valid(lastMic))canvas.setReplyMic(lastMic);
  if(changed){android.util.Log.i("ArrowCoach","Cue="+key+" target="+rect.toShortString());}
 }
 private void show(){
  if(canvas!=null)return;
  canvas=new CoachCanvas(this);
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.setTitle("WhatsApp arrows");
  wm.addView(canvas,p);
  toolbar=new LinearLayout(this);toolbar.setGravity(Gravity.CENTER_VERTICAL);toolbar.setPadding(dp(4),dp(2),dp(4),dp(2));GradientDrawable bg=new GradientDrawable();bg.setColor(Color.rgb(28,48,39));bg.setCornerRadius(dp(26));toolbar.setBackground(bg);toolbar.setElevation(dp(5));
  TextView grip=new TextView(this);grip.setText("⠿");grip.setTextSize(23);grip.setTextColor(Color.WHITE);grip.setGravity(Gravity.CENTER);toolbar.addView(grip,new LinearLayout.LayoutParams(dp(28),dp(44)));
  retryButton=toolbarButton("↶","ફરી બોલો · Try again",()->{retryRequested=true;inspect();});retryButton.setVisibility(View.GONE);
  Button pause=toolbarButton(paused?"▶":"Ⅱ","થોભાવો",()->{paused=!paused;if(paused)hideFabBlock();if(canvas!=null)canvas.setVisibility(paused?View.GONE:View.VISIBLE);for(int i=0;i<toolbar.getChildCount();i++)if(toolbar.getChildAt(i) instanceof Button&&"થોભાવો".contentEquals(toolbar.getChildAt(i).getContentDescription()))((Button)toolbar.getChildAt(i)).setText(paused?"▶":"Ⅱ");});
  toolbarParams=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);toolbarParams.gravity=Gravity.TOP|Gravity.RIGHT;toolbarParams.x=dp(10);toolbarParams.y=dp(93);toolbarParams.setTitle("Guide controls");wm.addView(toolbar,toolbarParams);
  grip.setOnTouchListener(new View.OnTouchListener(){float x,y;int oldX,oldY;public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==0){x=e.getRawX();y=e.getRawY();oldX=toolbarParams.x;oldY=toolbarParams.y;return true;}if(e.getAction()==2){toolbarParams.x=Math.max(0,oldX-(int)(e.getRawX()-x));toolbarParams.y=Math.max(dp(30),Math.min(canvas.getHeight()-dp(65),oldY+(int)(e.getRawY()-y)));wm.updateViewLayout(toolbar,toolbarParams);return true;}return true;}});
 }
 private Button toolbarButton(String label,String description,Runnable action){Button b=new Button(this);b.setText(label);b.setTextSize(24);b.setTextColor(Color.WHITE);b.setBackgroundColor(Color.TRANSPARENT);b.setPadding(0,0,0,0);b.setMinimumWidth(0);b.setMinWidth(0);b.setContentDescription(description);toolbar.addView(b,new LinearLayout.LayoutParams(dp(44),dp(44)));b.setOnClickListener(v->action.run());return b;}
 private void hide(){hideFabBlock();clearComposerDock();if(canvas!=null){try{wm.removeView(canvas);}catch(Exception ignored){}canvas=null;}if(toolbar!=null){try{wm.removeView(toolbar);}catch(Exception ignored){}toolbar=null;retryButton=null;}}
}
