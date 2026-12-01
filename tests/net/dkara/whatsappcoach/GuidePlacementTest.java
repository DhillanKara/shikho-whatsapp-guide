package net.dkara.whatsappcoach;
public class GuidePlacementTest {
 static void check(String name,float l,float r,float anchor,float width,float arrow,boolean connection,float expected){
  float left=GuidePlacement.cardLeft(l,r,anchor,width,arrow,connection,32);
  if(Math.abs(left-expected)>.01f)throw new AssertionError(name+": wrong message alignment "+left);
  if(left<l-.01f||left+width>r+.01f)throw new AssertionError(name+": card outside composer");
  if(connection&&(arrow<left+32-.01f||arrow>left+width-32+.01f))throw new AssertionError(name+": arrow detached from card");
 }
 public static void main(String[] args){
  check("folded incoming",21,887,41,500,109,true,41);
  check("unfolded chat pane",921,2100,940,500,1009,true,940);
  check("split screen incoming",21,950,41,500,109,true,41);
  check("narrow incoming",16,344,20,300,58,true,20);
  check("right boundary",21,887,700,500,750,true,387);
  check("own message",21,887,290,500,0,false,290);
  // Swept widths and offsets check that a valid connection always fits.
  for(int offset:new int[]{0,600,1100})for(int available=280;available<=1100;available+=20){
   float left=GuidePlacement.cardLeft(offset,offset+available,offset+20,240,offset+70,true,24);
   if(left<offset||left+240>offset+available||offset+70<left+24||offset+70>left+216)throw new AssertionError("sweep");
  }
  for(float density:new float[]{1,2,2.667f,3.5f})for(float y:new float[]{600,1200,2300})for(float height:new float[]{36,48,64}){
   float top=GuidePlacement.captionAboveArrow(y,10*density,32*density,8*density,height*density);
   float captionBottom=top+height*density,arrowTail=y-42*density,arrowTip=y-10*density;
   if(Math.abs(arrowTail-captionBottom-8*density)>.01f)throw new AssertionError("caption/arrow overlap");
   if(arrowTip>=y||top>=captionBottom)throw new AssertionError("arrow/bin ordering");
  }
  for(float density:new float[]{1,2,2.667f,3.5f}){
   float circleTop=2200,captionHeight=64*density;
   float captionTop=GuidePlacement.captionAboveArrow(circleTop,10*density,32*density,0,captionHeight);
   float arrowTail=circleTop-42*density;
   if(Math.abs(captionTop+captionHeight-arrowTail)>.01f)throw new AssertionError("retry mic arrow detached");
  }
  for(float density:new float[]{1,2,2.667f,3.5f})for(float bubbleTop:new float[]{600,1200,1900}){
   float height=64*density;
   float captionTop=GuidePlacement.warningCaptionTop(bubbleTop,12*density,height);
   if(captionTop+height> bubbleTop-12*density+.01f)throw new AssertionError("warning covers bad waveform");
  }
  for(float density:new float[]{1,2,2.667f,3.5f})for(float bounce:new float[]{0,2,4})for(float size:new float[]{20,44,52}){
   float top=500*density,cardHeight=48*density;
   float cardTop=GuidePlacement.captionAboveArrow(top,8*density,48*density,0,cardHeight);
   float downTip=GuidePlacement.beforeEdge(top,8*density,bounce*density);
   if(downTip>=top||downTip<top-8*density-.01f)throw new AssertionError("arrow not at target edge");
   if(downTip-cardTop-cardHeight<40*density)throw new AssertionError("no room for arrow outside caption");
   float bottom=top+size*density,upTip=GuidePlacement.afterEdge(bottom,8*density,bounce*density);
   if(upTip<=bottom||upTip>bottom+8*density+.01f)throw new AssertionError("up arrow covers control");
  }
  for(float density:new float[]{1,2,2.667f,3.5f}){
   if(!GuidePlacement.playNeedsSideRoute(900*density,895*density,8*density,48*density))throw new AssertionError("Fold bottom note needs side route");
   if(GuidePlacement.playNeedsSideRoute(900*density,700*density,8*density,48*density))throw new AssertionError("tall group keeps its direct arrow");
   for(float width:new float[]{280,360,410,840}){
    float bend=GuidePlacement.sideBend(width*density,(width-12)*density,70*density,40*density,12*density);
    if(bend> (width-12)*density+.01f)throw new AssertionError("curve clipped at right edge");
    float tip=GuidePlacement.afterEdge(70*density,8*density,4*density);
    if(tip<=70*density||tip+20*density>=bend)throw new AssertionError("side arrow lacks room for a full head");
   }
  }
  System.out.println("PASS: 6 placement cases and 126 width/offset cases; 36 caption/arrow separation cases; 4 connected microphone cases; 12 unobscured warning cases; 36 action-edge cases; 24 compact-arrow routing cases");
 }
}
