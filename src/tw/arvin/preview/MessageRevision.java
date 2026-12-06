package tw.arvin.preview;

final class MessageRevision {
 static boolean matches(String first,String second,String sender,boolean samePost,long oldTime,long newTime,
                        boolean direct,boolean alternateFormat){
   if(first.equals(second) && StickerRevision.matches(first,sender,samePost && alternateFormat,oldTime,newTime))return true;
   if(!samePost && (oldTime!=newTime || direct))return false;
   if(first.equals(second))return oldTime==newTime;
   String shortText=first.length()<second.length()?first:second;
   String longText=first.length()<second.length()?second:first;
   shortText=shortText.replaceFirst("(?:…+|\\.{3})$","").trim();
   return shortText.length()>=24 && longText.startsWith(shortText)
     && (Math.abs(oldTime-newTime)<=3000 || (samePost && shortText.length()>=40));
 }
}
