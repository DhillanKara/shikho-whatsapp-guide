package net.dkara.whatsappcoach;
/** Flat readings are immediate; a sound reading needs confirmation. */
final class WaveformDecision {
 private int value=0;
 private boolean candidate=false;
 void reset(){value=0;candidate=false;}
 int accept(int measured){
  if(measured==2){value=2;candidate=false;}
  else if(measured==1){if(candidate||value==1)value=1;candidate=true;}
  else candidate=false;
  return value;
 }
}
