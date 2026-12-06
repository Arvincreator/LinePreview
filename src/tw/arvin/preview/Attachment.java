package tw.arvin.preview;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import java.io.ByteArrayOutputStream;

final class Attachment {
 static boolean capture(Context c,long id,Bundle message,Notification original,boolean single,String pkg){
  Object data=message==null?null:message.get("uri");
  String type=message==null?"":message.getString("type","");
  boolean uriImage=data instanceof Uri && type.startsWith("image/");
  Object picture=single?original.extras.get(Notification.EXTRA_PICTURE):null;
  if(!uriImage && !(picture instanceof Bitmap))return false;
  SQLiteDatabase db=History.get(c).getWritableDatabase();
  try(Cursor exists=db.rawQuery("SELECT 1 FROM attachments WHERE id=?",new String[]{Long.toString(id)})){
   if(exists.moveToFirst())return false;
  }
  try{
   Bitmap thumb=null;
   if(uriImage){
    Uri uri=(Uri)data;
    ProviderInfo owner="content".equals(uri.getScheme())?c.getPackageManager().resolveContentProvider(uri.getAuthority(),0):null;
    if(owner!=null && pkg.equals(owner.packageName)){
     thumb=ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(),uri),(decoder,info,source)->{
      int w=info.getSize().getWidth(),h=info.getSize().getHeight();
      double scale=Math.min(1,480.0/Math.max(w,h));
      decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
      decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
     });
    }
   }
   if(thumb==null && picture instanceof Bitmap){
    Bitmap image=(Bitmap)picture;
    double scale=Math.min(1,480.0/Math.max(image.getWidth(),image.getHeight()));
    thumb=Bitmap.createScaledBitmap(image,Math.max(1,(int)(image.getWidth()*scale)),Math.max(1,(int)(image.getHeight()*scale)),true);
    if(thumb.getConfig()==Bitmap.Config.HARDWARE)thumb=thumb.copy(Bitmap.Config.ARGB_8888,false);
   }
   if(thumb==null)return false;
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   if(!thumb.compress(Bitmap.CompressFormat.WEBP,85,bytes))return false;
   db.execSQL("INSERT OR IGNORE INTO attachments(id,image) SELECT id,? FROM items WHERE id=?",new Object[]{bytes.toByteArray(),id});
   return true;
  }catch(Exception unavailable){return false;}
 }
 static Bitmap load(Context context,long id){
  try(Cursor c=History.get(context).getReadableDatabase().rawQuery("SELECT image FROM attachments WHERE id=?",new String[]{Long.toString(id)})){
   if(!c.moveToFirst())return null;
   byte[] bytes=c.getBlob(0);
   return BitmapFactory.decodeByteArray(bytes,0,bytes.length);
  }
 }
}
