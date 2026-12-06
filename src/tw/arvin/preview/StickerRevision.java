package tw.arvin.preview;

final class StickerRevision {
 static boolean matches(String body,String sender,boolean samePost,long oldTime,long newTime){
  String text=body.trim();
  if(!sender.isEmpty() && text.startsWith(sender))text=text.substring(sender.length()).trim();
  if(!text.matches("傳送了(?:一張)?貼圖[。！!]?"))return false;
  // Separate posts require identical timestamps. Revisions of one post can
  // have small clock differences between plain and messaging-style payloads.
  return oldTime==newTime || (samePost && Math.abs(newTime-oldTime)<=1500);
 }
}
