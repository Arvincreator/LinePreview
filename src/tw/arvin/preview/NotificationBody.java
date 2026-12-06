package tw.arvin.preview;

final class NotificationBody {
 // Only extend a fragment if the alternate field starts with that same text.
 static String extend(String body,String candidate,String sender){
  if(body.isEmpty())return candidate;
  String prefix=body.replaceFirst("(?:…+|\\.{3})$","").trim();
  if(prefix.isEmpty())return body;
  if(!candidate.startsWith(prefix) && !sender.isEmpty()){
   for(String separator:new String[]{"：",": "}){
    String label=sender+separator;
    if(candidate.startsWith(label)){
     candidate=candidate.substring(label.length()).trim();
     break;
    }
   }
  }
  return candidate.startsWith(prefix) && candidate.length()>prefix.length() && !candidate.equals(body)
    && !candidate.equals(prefix+"…") && !candidate.equals(prefix+"...") ? candidate : body;
 }
}
