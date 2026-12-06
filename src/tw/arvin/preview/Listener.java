package tw.arvin.preview;
import android.app.*;
import android.content.*;
import android.os.*;
import android.service.notification.*;
import java.util.*;
import org.json.JSONArray;

public class Listener extends NotificationListenerService{
 static final String TAP_PREVIEW="notificationTapPreview";
 static final String CHANNEL="message_preview";
 static NotificationManager manager(Context c){return c.getSystemService(NotificationManager.class);}
 static boolean ready(Context c){
  NotificationManager m=manager(c);
  NotificationChannel ch=m.getNotificationChannel(CHANNEL);
  if(ch==null){
   ch=new NotificationChannel(CHANNEL,"逐則訊息預覽",NotificationManager.IMPORTANCE_DEFAULT);
   ch.enableVibration(true);
   ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
   m.createNotificationChannel(ch);
   ch=m.getNotificationChannel(CHANNEL);
  }
  return m.areNotificationsEnabled() && ch!=null && ch.getImportance()!=NotificationManager.IMPORTANCE_NONE;
 }
 static final android.util.LruCache<Long,PendingIntent> links=new android.util.LruCache<>(300);
 static String str(CharSequence s){return s==null?"":s.toString().trim();}
 static volatile Listener connected;
 @Override public void onListenerDisconnected(){if(connected==this)connected=null;super.onListenerDisconnected();}
 @Override public void onListenerConnected(){
  super.onListenerConnected();connected=this;
  StatusBarNotification[] active=getActiveNotifications();
  if(active!=null)for(StatusBarNotification item:active)queueNotification(item,true);
 }
 public void onNotificationPosted(StatusBarNotification s){queueNotification(s,false);}
 void queueNotification(StatusBarNotification s,boolean restore){
  if(s==null)return;
  String source;
  switch(s.getPackageName()){
   case "jp.naver.line.android": source="LINE"; break;
   case "com.gworks.oneapp.works": source="LINE WORKS"; break;
   default: return;
  }
  worker.execute(()->receive(s,source,restore));
 }
 final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
 public void onDestroy(){if(connected==this)connected=null;worker.shutdown();super.onDestroy();}
 void receive(StatusBarNotification s,String source,boolean restore){
  Notification n=s.getNotification();
  if(n==null||s.isOngoing()||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0||Notification.CATEGORY_CALL.equals(n.category)||n.fullScreenIntent!=null)return;
  Bundle e=n.extras;if(e==null)return;
  String title=str(e.getCharSequence(Notification.EXTRA_TITLE));
  String room=str(e.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
  Parcelable[] batch=e.getParcelableArray(Notification.EXTRA_MESSAGES);
  // A re-post changes postTime even when it represents the same message.
  long eventTime=n.when>0?n.when:s.getPostTime();
  String route=routeOf(s);
  boolean previewAvailable=false,handled=false;
  Set<Long> used=new HashSet<>();
  Map<String,Integer> occurrences=new HashMap<>();
  if(batch!=null)for(Parcelable p:batch){
   if(!(p instanceof Bundle))continue; Bundle b=(Bundle)p;
   String body=str(b.getCharSequence("text"));if(body.isEmpty())continue;
   Person person=b.getParcelable("sender_person");String sender=str(person==null?b.getCharSequence("sender"):person.getName());
   String label=room.isEmpty()?title:room;
   long ts=b.getLong("time",0);
   if(ts<=0)ts=eventTime;
   String key=messageKey(s,label,sender.isEmpty()?label:sender,body,ts);
   int count=occurrences.containsKey(key)?occurrences.get(key)+1:1;occurrences.put(key,count);
   handled=true; previewAvailable=save(n,source,key+"#"+count,label,!sender.isEmpty()&&!sender.equals(label)?sender+"："+body:body,ts,person==null?null:person.getIcon(),p==batch[batch.length-1]?n.getLargeIcon():null,p!=batch[batch.length-1],used,restore,route,sender,body);
  }
  if(!handled){
   String body=str(e.getCharSequence(Notification.EXTRA_BIG_TEXT));if(body.isEmpty())body=str(e.getCharSequence(Notification.EXTRA_TEXT));
   if(body.isEmpty())return;
   String key=messageKey(s,title,title,body,eventTime)+"#1";
   previewAvailable=save(n,source,key,title,body,eventTime,null,n.getLargeIcon(),false,used,restore,route,null,body);
  }
  if(previewAvailable && getSharedPreferences("ui",0).getBoolean(source.equals("LINE")?"hide":"hideWorks",false) && s.isClearable())cancelNotification(s.getKey());
 }
 static String routeOf(StatusBarNotification s){
  String shortcut=s.getNotification().getShortcutId();
  return shortcut==null || shortcut.isEmpty()?null:new JSONArray().put(s.getPackageName()).put(s.getUid()).put(shortcut).toString();
 }
 private static String messageKey(StatusBarNotification notification,String label,String sender,String body,long time){
  return new JSONArray().put(notification.getKey()).put(label).put(sender).put(body).put(time).toString();
 }
 // A repeated LINE post can arrive even after we canceled the original.
 // Use the history ID (including aliases) to recognize a delivered replacement.
 final android.util.LruCache<Long,Boolean> delivered=new android.util.LruCache<>(300);
 boolean alreadyDelivered(long id){
  if(Boolean.TRUE.equals(delivered.get(id)))return true;
  for(StatusBarNotification active:manager(this).getActiveNotifications()){
   if(active.getId()==(int)id && active.getTag()==null && CHANNEL.equals(active.getNotification().getChannelId())){
    delivered.put(id,true);
    return true;
   }
  }
  return false;
 }
 boolean save(Notification original,String source,String key,String title,String body,long time,android.graphics.drawable.Icon senderIcon,android.graphics.drawable.Icon largeIcon,boolean earlier,Set<Long> used,boolean restore,String route,String sender,String message){
  PendingIntent target=original.contentIntent;
  String label="【"+source+"】"+title;
  History history=History.get(this);
  String sub=str(original.extras.getCharSequence(Notification.EXTRA_SUB_TEXT));
  String room=str(original.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
  String roomName=sub.isEmpty()||sub.equals(title)?room:sub;
  if(roomName.equals(title)||roomName.equals(source))roomName="";
  long id=restore?-1:history.add(key,label,body,time,roomName,earlier,used);
  boolean fresh=id>=0;
  if(!fresh)id=history.idForToken(key);
  if(id<0)return false;
  String pkg=source.equals("LINE")?"jp.naver.line.android":"com.gworks.oneapp.works";
  if(target!=null && !pkg.equals(target.getCreatorPackage()))target=null;
  if(target!=null){
   links.put(id,target);
   if(route!=null)history.rememberRoute(id,route);
  }
  if(!fresh){
   if(!roomName.isEmpty())history.fillRoomName(id,roomName);
   return !earlier && alreadyDelivered(id);
  }
  Avatar avatar=Avatar.read(this,senderIcon,"傳送者頭像");
  if(avatar==null)avatar=Avatar.read(this,largeIcon,"通知圖示");
  if(avatar!=null)avatar.store(this,id);
  getSharedPreferences("ui",0).edit().putLong("last",id).apply();
  if(!ready(this))return false;
  PendingIntent detail=PendingIntent.getActivity(this,(int)id,Preview.intent(this,id),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  boolean previewFirst=getSharedPreferences("ui",0).getBoolean(TAP_PREVIEW,false);
  PendingIntent open=previewFirst || target==null ? detail : target;
  Notification.Builder builder=new Notification.Builder(this,CHANNEL).setOnlyAlertOnce(true).setSmallIcon(R.drawable.bubble).setWhen(time).setShowWhen(true).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true);
  builder.addAction(new Notification.Action.Builder(null,"預覽",detail).build());
  if(previewFirst && target!=null)
   builder.addAction(new Notification.Action.Builder(null,"開啟 "+source+" 對話",target).build());
  MessageDisplay display=new MessageDisplay(label,body,key,roomName);
  if(!Avatar.groupSender(key,title).isEmpty() && !display.room.isEmpty()){
   String heading=display.speaker+" · "+display.room;
   builder.setContentTitle(heading).setContentText(display.body)
    .setStyle(new Notification.BigTextStyle().setBigContentTitle(heading).bigText(display.body));
   sub="";
  }else if(sender!=null){
   String name=sender.isEmpty()?title:sender;
   if(name.isEmpty())name=source;
   Person.Builder author=new Person.Builder().setName(name);
   if(avatar!=null)author.setIcon(android.graphics.drawable.Icon.createWithBitmap(avatar.bitmap));
   Notification.MessagingStyle style=new Notification.MessagingStyle(new Person.Builder().setName("我").build());
   boolean group=original.extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION,!room.isEmpty()&&!room.equals(name));
   style.setGroupConversation(group);
   if(group&&!room.isEmpty())style.setConversationTitle(room);
   style.addMessage(message,time,author.build());
   builder.setStyle(style);
  }else{
   builder.setContentTitle(title).setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message));
   if(sub.isEmpty())sub=room;
  }
  if(!sub.isEmpty()&&!sub.equals(title))builder.setSubText(sub);
  if(avatar!=null)builder.setLargeIcon(avatar.bitmap);
  Notification preview=builder.build();
  try{manager(this).notify((int)id,preview);delivered.put(id,true);return true;}catch(SecurityException ignored){return false;}
 }
}
