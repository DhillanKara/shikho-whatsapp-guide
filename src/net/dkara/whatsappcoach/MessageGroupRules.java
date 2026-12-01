package net.dkara.whatsappcoach;
/** A date header may be nested inside the first message row of a new day. */
final class MessageGroupRules {
 static boolean isMessage(String name){
  return name.startsWith("conversation_row_")&&!name.contains("call")&&!name.contains("date_divider")&&!name.contains("unread")&&!name.contains("system")&&!name.contains("notification");
 }
 static boolean isDivider(String name){
  return name.equals("conversation_row_date_divider")||name.equals("date_divider")||name.equals("date_header")||name.equals("unread_divider")||name.equals("conversation_row_unread")||name.equals("unread_messages_divider");
 }
}
