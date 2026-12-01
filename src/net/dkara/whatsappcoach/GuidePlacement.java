package net.dkara.whatsappcoach;

/** Shared placement math, independent of Android so display widths can be tested. */
final class GuidePlacement {
 static boolean playNeedsSideRoute(float cardTop,float controlBottom,float gap,float minimumRun){return cardTop-controlBottom-gap<minimumRun;}
 static float sideBend(float screenWidth,float cardRight,float controlRight,float outward,float margin){return Math.min(screenWidth-margin,Math.max(cardRight+outward,controlRight+outward));}
 static float beforeEdge(float edge,float gap,float bounce){return edge-gap+bounce;}
 static float afterEdge(float edge,float gap,float bounce){return edge+gap-bounce;}
 static float warningCaptionTop(float bubbleTop,float gap,float captionHeight){return bubbleTop-gap-captionHeight;}
 static float captionAboveArrow(float circleTop,float tipGap,float arrowHeight,float captionGap,float captionHeight){
  return circleTop-tipGap-arrowHeight-captionGap-captionHeight;
 }
 static float cardLeft(float availableLeft,float availableRight,float anchorLeft,float width,float arrowX,boolean arrow,float inset){
  float maxLeft=Math.max(availableLeft,availableRight-width);
  float left=Math.max(availableLeft,Math.min(maxLeft,anchorLeft));
  if(arrow&&arrowX<left+inset)left=Math.max(availableLeft,Math.min(maxLeft,arrowX-inset));
  if(arrow&&arrowX>left+width-inset)left=Math.max(availableLeft,Math.min(maxLeft,arrowX-width+inset));
  return left;
 }
}
