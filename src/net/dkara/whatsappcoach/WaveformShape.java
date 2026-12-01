package net.dkara.whatsappcoach;
/** Measures only the waveform stroke connected to its centre line. */
final class WaveformShape {
 static int height(boolean[] marks){
  int centre=marks.length/2,seed=-1,search=Math.max(1,Math.round(marks.length*.12f));
  for(int d=0;d<=search&&seed<0;d++){
   if(centre-d>=0&&marks[centre-d])seed=centre-d;
   else if(centre+d<marks.length&&marks[centre+d])seed=centre+d;
  }
  if(seed<0)return 0;
  int top=seed,bottom=seed;
  while(top>0&&marks[top-1])top--;
  while(bottom+1<marks.length&&marks[bottom+1])bottom++;
  return bottom-top+1;
 }
}
