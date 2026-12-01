package net.dkara.whatsappcoach;
public class MessageGroupRulesTest {
 static void check(boolean ok){if(!ok)throw new AssertionError("message group boundary");}
 public static void main(String[] args){
  check(MessageGroupRules.isMessage("conversation_row_voice_note"));
  check(MessageGroupRules.isMessage("conversation_row_text"));
  check(MessageGroupRules.isMessage("conversation_row_video"));
  check(!MessageGroupRules.isMessage("conversation_row_call"));
  check(!MessageGroupRules.isMessage("conversation_row_call_log"));
  check(!MessageGroupRules.isMessage("conversation_row_missed_voice_call"));
  check(MessageGroupRules.isDivider("conversation_row_date_divider"));
  check(!MessageGroupRules.isDivider("date")); // A message timestamp does not split the group.
  String[] rows={"conversation_row_voice_note","conversation_row_voice_note","conversation_row_voice_note","conversation_row_call"};
  boolean[] headers={false,false,true,false};int included=0;
  for(int i=0;i<rows.length;i++){if(!MessageGroupRules.isMessage(rows[i]))break;included++;if(headers[i])break;}
  check(included==3);
  System.out.println("PASS: content rows, call exclusion, embedded date header, and timestamp handling");
 }
}
