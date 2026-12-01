package net.dkara.whatsappcoach;
public class WaveformDecisionTest {
 static void check(int expected,int actual){if(expected!=actual)throw new AssertionError("expected "+expected+" got "+actual);}
 public static void main(String[] args){
  WaveformDecision d=new WaveformDecision();
  check(2,d.accept(2)); // A single flat reading must show red immediately.
  d.reset();check(0,d.accept(1));check(2,d.accept(2)); // No normal-caption flash before a flat result.
  d.reset();check(0,d.accept(1));check(1,d.accept(1)); // Real speech confirmed promptly.
  check(1,d.accept(-1)); // Temporary unreadable captures preserve a known result.
  check(2,d.accept(2));check(2,d.accept(-1));check(2,d.accept(1));check(1,d.accept(1));
  d.reset();check(0,d.accept(1));check(0,d.accept(-1));check(0,d.accept(1));
  System.out.println("PASS: immediate red, confirmed sound, transient failures, and reset");
 }
}
