package net.dkara.whatsappcoach;
import java.nio.file.*;
public class WaveformShapeTest {
 static void check(String name,boolean[] marks,int expected){if(WaveformShape.height(marks)!=expected)throw new AssertionError(name);}
 public static void main(String[] args)throws Exception{
  boolean[] flat=new boolean[68];for(int y=30;y<38;y++)flat[y]=true;
  check("flat dots",flat,8);
  for(int y=51;y<68;y++)flat[y]=true;
  check("duration text below dots",flat,8);
  boolean[] sound=new boolean[68];for(int y=10;y<58;y++)sound[y]=true;check("speech bar",sound,48);
  check("no waveform",new boolean[68],0);
  if(args.length>0){int count=0;for(String line:Files.readAllLines(Paths.get(args[0]))){boolean[] marks=new boolean[line.length()];for(int y=0;y<marks.length;y++)marks[y]=line.charAt(y)=='1';int h=WaveformShape.height(marks);if(h>0){count++;if(h>marks.length*.28f)throw new AssertionError("actual flat note classified as speech: "+h);}}if(count<100)throw new AssertionError("insufficient actual waveform dots");System.out.println("PASS: actual A52 flat waveform, "+count+" visible columns");}
  System.out.println("PASS: flat, duration contamination, speech, and missing waveform");
 }
}
