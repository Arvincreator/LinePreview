package tw.arvin.preview;

import android.content.Context;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.widget.*;
import java.io.ByteArrayOutputStream;

final class Avatar {
 final Bitmap bitmap;
 final String label;
 Avatar(Bitmap bitmap,String label){this.bitmap=bitmap;this.label=label;}
 static Avatar read(Context c,Icon icon,String label){
  if(icon==null)return null;
  try{
   Bitmap out;
   if(icon.getType()==Icon.TYPE_URI || icon.getType()==Icon.TYPE_URI_ADAPTIVE_BITMAP){
    if(!"content".equals(icon.getUri().getScheme()))return null;
    out=ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(),icon.getUri()),(d,i,s)->{
     d.setTargetSize(96,96);d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
    });
   }else{
    Drawable drawable=icon.loadDrawable(c);if(drawable==null)return null;
    if(drawable instanceof BitmapDrawable){
     Bitmap b=((BitmapDrawable)drawable).getBitmap();
     if(b.getConfig()==Bitmap.Config.HARDWARE)drawable=new BitmapDrawable(c.getResources(),b.copy(Bitmap.Config.ARGB_8888,false));
    }
    out=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);drawable.setBounds(0,0,96,96);drawable.draw(new Canvas(out));
   }
   return new Avatar(out,label);
  }catch(Exception ignored){return null;}
 }
 void store(Context c,long id){
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes);
  History.get(c).getWritableDatabase().execSQL("INSERT OR REPLACE INTO avatars(id,label,image) SELECT id,?,? FROM items WHERE id=?",new Object[]{label,bytes.toByteArray(),id});
 }
 static String groupSender(String token,String name){
  if(token==null)return "";
  int suffix=token.lastIndexOf("]#");
  if(suffix<0)return "";
  try{
   org.json.JSONArray fields=new org.json.JSONArray(token.substring(0,suffix+1));
   if(fields.length()<5)return "";
   String conversation=fields.getString(1),sender=fields.getString(2);
   return conversation.equals(name) && !conversation.isEmpty() && !sender.isEmpty() && !sender.equals(conversation) ? sender : "";
  }catch(org.json.JSONException ignored){return "";}
 }
 static String show(Context c,LinearLayout parent,long id,String title,String token){
  boolean line=title.startsWith("【LINE】");
  int square=line?History.get(c).squareFlag(id):-1;
  String event="";
  if(line){
   String name=title.substring("【LINE】".length()).trim();
   if(name.matches("(?:LINE\\s*)?未接來電"))event="未接來電";
   else if(square==1)event="社群";
   else if(!groupSender(token,name).isEmpty())event="群組";
  }
  try(Cursor cursor=History.get(c).getReadableDatabase().rawQuery("SELECT label,image FROM avatars WHERE id=?",new String[]{Long.toString(id)})){
   if(!cursor.moveToFirst())return event;
   byte[] bytes=cursor.getBlob(1);Bitmap bmp=BitmapFactory.decodeByteArray(bytes,0,bytes.length);if(bmp==null)return event;
   String label=cursor.getString(0);if(!event.isEmpty())label=event;
   else if(line){
    if("傳送者頭像".equals(label))label="好友/官方帳號";
    else if("通知圖示".equals(label))label=square==0?"":"社群";
   }
   int side=Math.round(40*c.getResources().getDisplayMetrics().density);ImageView view=new ImageView(c);
   GradientDrawable circle=new GradientDrawable();circle.setShape(GradientDrawable.OVAL);circle.setColor(0xff252525);view.setBackground(circle);view.setClipToOutline(true);view.setImageBitmap(bmp);view.setContentDescription(label);
   LinearLayout.LayoutParams frame=new LinearLayout.LayoutParams(side,side);
   frame.setMarginStart(Math.round(8*c.getResources().getDisplayMetrics().density));parent.addView(view,frame);
   return label;
  }
 }
}
