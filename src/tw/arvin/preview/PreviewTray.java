package tw.arvin.preview;
import android.app.*;
import android.content.*;
import android.service.notification.StatusBarNotification;
import java.util.*;

final class PreviewTray {
 static synchronized int limit(Context c){
  int n=c.getSharedPreferences("ui",0).getInt(Retention.KEY,Retention.DEFAULT);
  int cap=Retention.normalize(n);
  if(n!=cap)c.getSharedPreferences("ui",0).edit().putInt(Retention.KEY,cap).apply();
  return cap;
 }
 static boolean matches(Context c,StatusBarNotification s){
  return s!=null && c.getPackageName().equals(s.getPackageName()) && s.getTag()==null &&
   Listener.CHANNEL.equals(s.getNotification().getChannelId()) &&
   (s.getNotification().flags & Notification.FLAG_GROUP_SUMMARY)==0;
 }
 static Set<Integer> ids(Context c){
  Set<Integer> result=new HashSet<>();
  for(StatusBarNotification s:Listener.manager(c).getActiveNotifications())
   if(matches(c,s))result.add(s.getId());
  return result;
 }
 static String status(Context c){
  try{return "預覽 "+ids(c).size()+" / "+limit(c)+" 則";}
  catch(RuntimeException e){return "無法查詢預覽數量";}
 }
 static synchronized void trim(Context c,Integer incoming){
  try{
   int limit=limit(c);
   Set<Integer> active=ids(c);
   List<Integer> expired=Retention.expired(active,limit,incoming);
   for(int id:expired)Listener.manager(c).cancel(id);
   if(!expired.isEmpty())Diagnostics.log(c,"通知列","原有 "+active.size()+" 則，上限 "+limit+"，移除最舊 "+expired.size()+" 則");
  }catch(RuntimeException e){Diagnostics.log(c,"通知列","調整失敗 "+e.getClass().getSimpleName());}
 }
}
