package tw.arvin.preview;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.widget.Toast;

final class Chat {
 static void open(Activity activity,long id,String title){
  String pkg=title.startsWith("【LINE WORKS】")?"com.gworks.oneapp.works":"jp.naver.line.android";
  java.util.Map<Long,PendingIntent> active=new java.util.HashMap<>();
  for(android.service.notification.StatusBarNotification item:Listener.manager(activity).getActiveNotifications()){
   Notification n=item.getNotification();
   if(item.getTag()!=null || !Listener.CHANNEL.equals(n.getChannelId()))continue;
   PendingIntent original=n.contentIntent;
   if(n.actions!=null)for(Notification.Action a:n.actions){
    if(a.actionIntent!=null && pkg.equals(a.actionIntent.getCreatorPackage()))original=a.actionIntent;
   }
   active.put((long)item.getId(),original);
  }
  History history=History.get(activity);
  java.util.LinkedHashSet<PendingIntent> targets=new java.util.LinkedHashSet<>();
  for(long candidate:history.sameConversation(id)){
   targets.add(Listener.links.get(candidate));targets.add(active.get(candidate));
  }
  String route=history.routeFor(id);
  Listener listener=Listener.connected;
  if(listener!=null){
   try{
    android.service.notification.StatusBarNotification[] originals=listener.getActiveNotifications();
    if(originals!=null){
     for(android.service.notification.StatusBarNotification item:originals){
      Notification n=item.getNotification();
      if(!pkg.equals(item.getPackageName()) || n==null || (n.flags&Notification.FLAG_GROUP_SUMMARY)!=0)continue;
      if(route!=null && route.equals(Listener.routeOf(item)))targets.add(n.contentIntent);
     }
    }
   }catch(SecurityException ignored){/* Original notifications are unavailable. */}
  }
  for(PendingIntent target:targets){
    if(target==null || !pkg.equals(target.getCreatorPackage()))continue;
    try{
     ActivityOptions opts=ActivityOptions.makeBasic();
     if(Build.VERSION.SDK_INT>=34)opts.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
     target.send(activity,0,null,null,null,null,opts.toBundle());
     return;
    }catch(PendingIntent.CanceledException | SecurityException ignored){/* Try the next available link. */}
  }
  String name=pkg.equals("jp.naver.line.android")?"LINE":"LINE WORKS";
  new AlertDialog.Builder(activity).setTitle("無法開啟原聊天室").setMessage("目前無法從這則通知進入原聊天室。你可以留在預覽，或開啟應用程式。")
   .setNegativeButton("留在預覽",null).setPositiveButton("開啟 "+name,(dialog,which)->{
    Intent app=activity.getPackageManager().getLaunchIntentForPackage(pkg);
    if(app!=null)try{activity.startActivity(app);return;}catch(ActivityNotFoundException ignored){}
    Toast.makeText(activity,"無法開啟 "+name,Toast.LENGTH_SHORT).show();
   }).show();
 }
}
