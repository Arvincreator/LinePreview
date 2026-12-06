package tw.arvin.preview;

final class MessageDisplay {
 final String source;
 final String room;
 final String speaker;
 final String body;

 MessageDisplay(String title,String text,String token,String savedRoom){
  source=title.startsWith("【LINE WORKS】")?"LINE WORKS":"LINE";
  String prefix="【"+source+"】";
  String name=title.startsWith(prefix)?title.substring(prefix.length()):title;
  String sender=Avatar.groupSender(token,name);
  if(sender.isEmpty()){
   room=savedRoom;
   speaker=name;
   body=text;
  }else{
   room=savedRoom.isEmpty()?name:savedRoom;
   speaker=sender;
   String senderPrefix=sender+"：";
   body=text.startsWith(senderPrefix)?text.substring(senderPrefix.length()):text;
  }
 }
}
