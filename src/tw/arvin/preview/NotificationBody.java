package tw.arvin.preview;

final class NotificationBody {
 static String raw(CharSequence text){return text==null?"":text.toString();}
 // Only extend a fragment if the alternate field starts with that same text.
 static String extend(String body,String candidate,String sender){
  if(body.isEmpty())return candidate;
  String prefix=body.replaceFirst("(?:…+|\\.{3})$","").trim();
  if(prefix.isEmpty())return body;
  if(!candidate.startsWith(prefix) && !sender.isEmpty()){
   for(String separator:new String[]{"：",": "}){
    String label=sender+separator;
    if(candidate.startsWith(label)){
     candidate=candidate.substring(label.length());
     break;
    }
   }
  }
  String comparable=candidate.trim();
  if(comparable.equals(body.trim()))return candidate.length()>body.length()?candidate:body;
  return comparable.startsWith(prefix) && comparable.length()>prefix.length() && !candidate.equals(body)
    && !comparable.equals(prefix+"…") && !comparable.equals(prefix+"...") ? candidate : body;
 }
}
