package tw.arvin.preview;
import android.app.*;
import android.content.*;
import android.os.*;
import android.service.notification.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONArray;

public class Listener extends NotificationListenerService{
 static final String TAP_PREVIEW="notificationTapPreview";
 static final String CHANNEL="message_preview";
 static NotificationManager manager(Context c){return c.getSystemService(NotificationManager.class);}
 static void clearPreviewNotifications(Context context){
  NotificationManager notifications=manager(context);
  for(StatusBarNotification item:notifications.getActiveNotifications()){
   if(item.getTag()==null && CHANNEL.equals(item.getNotification().getChannelId()) && History.get(context).item(item.getId())==null)
    notifications.cancel(item.getId());
  }
 }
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
 @Override public void onListenerDisconnected(){if(connected==this)connected=null;super.onListenerDisconnected();
  Diagnostics.log(this,"服務","已斷線");
  try{
   ComponentName name=new ComponentName(this,Listener.class);
   if(connected==null && manager(this).isNotificationListenerAccessGranted(name)){
    requestRebind(name);Diagnostics.log(this,"服務","已要求重新連線");
   }
  }catch(RuntimeException e){Diagnostics.log(this,"服務","重新連線失敗");}
 }
 @Override public void onListenerConnected(){
  super.onListenerConnected();connected=this;Diagnostics.log(this,"服務","已連線");clearPreviewNotifications(this);
  worker.execute(()->PreviewTray.trim(this,null));
  StatusBarNotification[] active=getActiveNotifications();
  if(active!=null)for(StatusBarNotification item:active)queueNotification(item,true);
 }
 public void onNotificationPosted(StatusBarNotification s){
  if(own(s)){
   observed.put(s.getId(),true);
   if(!worker.isShutdown() && trimQueued.compareAndSet(false,true))
    worker.execute(()->{trimQueued.set(false);PreviewTray.trim(this,null);});
   return;
  }
  queueNotification(s,false);
 }
 void queueNotification(StatusBarNotification s,boolean restore){
  if(s==null)return;
  String source;
  switch(s.getPackageName()){
   case "jp.naver.line.android": source="LINE"; break;
   case "com.gworks.oneapp.works": source="LINE WORKS"; break;
   default: return;
  }
  worker.execute(()->{
   long due=SystemClock.elapsedRealtime()+1000;
   if(connected!=this)return;
   try{receive(s,source,restore);}
   catch(RuntimeException e){Diagnostics.log(this,source,"處理失敗 "+e.getClass().getSimpleName());return;}
   String id=communityId(s);
   if(id==null)return;
   String key=s.getKey();
   if(id.equals(pending.put(key,id)))return;
   worker.schedule(()->reread(key,id,source),Math.max(0,due-SystemClock.elapsedRealtime()),TimeUnit.MILLISECONDS);
  });
 }
 final ScheduledThreadPoolExecutor worker=new ScheduledThreadPoolExecutor(1);
 {worker.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);}
 final Map<String,String> pending=new HashMap<>();
 private static String communityId(StatusBarNotification s){
  Notification n=s.getNotification();
  if(!"jp.naver.line.android".equals(s.getPackageName()) || n==null || n.extras==null ||
     !Boolean.TRUE.equals(n.extras.get("line.square.notification")) || s.isOngoing() ||
     (n.flags&Notification.FLAG_GROUP_SUMMARY)!=0 || Notification.CATEGORY_CALL.equals(n.category) || n.fullScreenIntent!=null)return null;
  Parcelable[] batch=n.extras.getParcelableArray(Notification.EXTRA_MESSAGES);
  if(batch!=null && batch.length>1)return null;
  Bundle entry=batch!=null && batch.length==1 && batch[0] instanceof Bundle?(Bundle)batch[0]:null;
  return nativeId(s,entry,true,true);
 }
 private StatusBarNotification activeMatch(String key,String id){
  StatusBarNotification[] active=getActiveNotifications(new String[]{key});
  if(active!=null)for(StatusBarNotification current:active)
   if(current!=null && key.equals(current.getKey()) && id.equals(communityId(current)))return current;
  return null;
 }
 private boolean shouldHide(StatusBarNotification s,String source){
  return s.isClearable() && getSharedPreferences("ui",0).getBoolean(source.equals("LINE")?"hide":"hideWorks",false);
 }
 private void reread(String key,String id,String source){
  if(!id.equals(pending.get(key)))return;
  pending.remove(key);
  if(connected!=this)return;
  try{
   StatusBarNotification current=activeMatch(key,id);
   if(current!=null)receive(current,source,true);
  }catch(SecurityException ignored){}
 }
 public void onDestroy(){if(connected==this)connected=null;worker.shutdown();super.onDestroy();}
 boolean receive(StatusBarNotification s,String source,boolean restore){
  if(!restore)getSharedPreferences("ui",0).edit().putLong("received"+source,System.currentTimeMillis()).apply();
  Notification n=s.getNotification();
  if(n==null||s.isOngoing()||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0||Notification.CATEGORY_CALL.equals(n.category)||n.fullScreenIntent!=null)return false;
  Bundle e=n.extras;if(e==null)return false;
  String title=str(e.getCharSequence(Notification.EXTRA_TITLE));
  String room=str(e.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
  Parcelable[] batch=e.getParcelableArray(Notification.EXTRA_MESSAGES);
  // A re-post changes postTime even when it represents the same message.
  long eventTime=n.when>0?n.when:s.getPostTime();
  String route=routeOf(s);
  boolean line = source.equals("LINE");
  int square = line && e.get("line.square.notification") instanceof Boolean ? (e.getBoolean("line.square.notification") ? 1 : 0) : -1;
  boolean previewAvailable=false,handled=false;
  Set<Long> used=new HashSet<>();
  Map<String,Integer> occurrences=new HashMap<>();
  if(batch!=null)for(Parcelable p:batch){
   if(!(p instanceof Bundle))continue; Bundle b=(Bundle)p;
   String body=NotificationBody.raw(b.getCharSequence("text"));if(body.isEmpty() && b.get("uri")!=null && b.getString("type","").startsWith("image/"))body="傳送了圖片";
   if(body.isEmpty())continue;
   Person person=b.getParcelable("sender_person");String sender=str(person==null?b.getCharSequence("sender"):person.getName());
   {
    body=extendedBody(body,NotificationBody.raw(e.getCharSequence(Notification.EXTRA_TEXT)),sender,batch,b);
    body=extendedBody(body,NotificationBody.raw(e.getCharSequence(Notification.EXTRA_BIG_TEXT)),sender,batch,b);
    body=extendFromLines(body,e,sender,batch,b);
   }
   String label=room.isEmpty()?title:room;
   long ts=b.getLong("time",0);
   if(ts<=0)ts=eventTime;
   String nativeId=nativeId(s,b,batch.length==1,line);
   String key=messageKey(s,label,sender.isEmpty()?label:sender,body,ts,nativeId);
   int count=occurrences.containsKey(key)?occurrences.get(key)+1:1;occurrences.put(key,count);
   handled=true; previewAvailable=save(s,source,key+"#"+count,label,!sender.isEmpty()&&!sender.equals(label)?sender+"："+body:body,ts,person==null?null:person.getIcon(),p==batch[batch.length-1]?n.getLargeIcon():null,p!=batch[batch.length-1],used,restore,route,sender,body,b,batch.length==1,nativeId,square);
  }
  if(!handled){
   String body=NotificationBody.raw(e.getCharSequence(Notification.EXTRA_BIG_TEXT));body=NotificationBody.extend(body,NotificationBody.raw(e.getCharSequence(Notification.EXTRA_TEXT)),"");
   if(!body.isEmpty())body=extendFromLines(body,e,title,new Parcelable[0],null);
   if(body.isEmpty() && e.get(Notification.EXTRA_PICTURE) instanceof android.graphics.Bitmap)body="傳送了圖片";
   if(body.isEmpty())return false;
   String nativeId=nativeId(s,null,batch==null || batch.length<=1,line);
   String key=messageKey(s,title,title,body,eventTime,nativeId)+"#1";
   previewAvailable=save(s,source,key,title,body,eventTime,null,n.getLargeIcon(),false,used,restore,route,null,body,null,true,nativeId,square);
  }
  return previewAvailable;
 }
 private String extendFromLines(String body,Bundle extras,String sender,Parcelable[] batch,Bundle current){
  CharSequence[] lines=extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
  if(lines==null)return body;
  String found=body;
  for(CharSequence line:lines){
   String match=extendedBody(body,NotificationBody.raw(line),sender,batch,current);
   if(match.equals(body))continue;
   if(match.startsWith(found) || found.equals(body))found=match;
   else if(!found.startsWith(match))return body;
  }
  return found;
 }
 private String extendedBody(String body,String candidate,String sender,Parcelable[] batch,Bundle current){
  String result=NotificationBody.extend(body,candidate,sender);
  if(result.equals(body))return body;
  // Reject aggregate text and ambiguous prefixes shared by multiple entries.
  for(Parcelable other:batch){
   if(other==current || !(other instanceof Bundle))continue;
   String text=NotificationBody.raw(((Bundle)other).getCharSequence("text"));
   if(!text.isEmpty() && (result.contains(text) || !NotificationBody.extend(text,candidate,sender).equals(text)))return body;
  }
  return result;
 }
 static String routeOf(StatusBarNotification s){
  String shortcut=s.getNotification().getShortcutId();
  return shortcut==null || shortcut.isEmpty()?null:new JSONArray().put(s.getPackageName()).put(s.getUid()).put(shortcut).toString();
 }
 private static String nativeId(StatusBarNotification notification, Bundle entry, boolean single, boolean line){
  if(!line)return null;
  Bundle extras=notification.getNotification().extras;
  Object value=entry==null?null:entry.get("line.message.id");
  if(value==null && single)value=extras.get("line.message.id");
  if(!(value instanceof String || value instanceof Long || value instanceof Integer))return null;
  String id=value.toString().trim();
  if(id.isEmpty() || "0".equals(id) || "-1".equals(id))return null;
  return new JSONArray().put(notification.getPackageName()).put(notification.getUid()).put(id).toString();
 }
 private static String messageKey(StatusBarNotification notification,String label,String sender,String body,long time,String nativeId){
  JSONArray fields=new JSONArray().put(notification.getKey()).put(label).put(sender).put(body).put(time);
  if(nativeId!=null)fields.put(nativeId);
  return fields.toString();
 }
 final android.util.LruCache<Integer,Boolean> observed=new android.util.LruCache<>(600);
 final java.util.concurrent.atomic.AtomicBoolean trimQueued=new java.util.concurrent.atomic.AtomicBoolean();
 boolean own(StatusBarNotification s){return PreviewTray.matches(this,s);}
 @Override public void onNotificationRemoved(StatusBarNotification s,RankingMap ranking,int reason){
  if(own(s)){
   observed.put(s.getId(),false);
   Diagnostics.log(this,"系統","預覽移除，原因碼 "+reason);
  }
 }
 boolean previewActive(long id){
  for(StatusBarNotification a:manager(this).getActiveNotifications())
   if(a.getId()==(int)id && own(a))return true;
  return false;
 }
 boolean sameOriginal(StatusBarNotification old){
  StatusBarNotification[] list=getActiveNotifications(new String[]{old.getKey()});
  if(list==null)return false;
  for(StatusBarNotification now:list){
   if(now!=null && now.getKey().equals(old.getKey()) && now.getPostTime()==old.getPostTime()
      && now.isClearable() && now.getNotification().when==old.getNotification().when
      && Objects.equals(communityId(now),communityId(old)))return true;
  }
  return false;
 }
 boolean mayRetry(StatusBarNotification s,long id){
  return Recovery.eligible(connected==this,ready(this),History.get(this).item(id)!=null,
    observed.get((int)id)!=null,previewActive(id),sameOriginal(s));
 }
 void recover(StatusBarNotification s,String source,long id,Notification preview,boolean latest){
  if(!mayRetry(s,id)){Diagnostics.log(this,source,"狀態已變更，停止補送");return;}
  SharedPreferences prefs=getSharedPreferences("ui",0);
  int removed=0;
  synchronized(PreviewTray.class){
   Set<Integer> active=PreviewTray.ids(this);
   int limit=PreviewTray.limit(this);
   long now=System.currentTimeMillis();
   List<Integer> oldest=Recovery.oldest(active,(int)id,limit,now,prefs.getLong(Recovery.LAST,0L));
   if(!oldest.isEmpty() && mayRetry(s,id) && prefs.edit().putLong(Recovery.LAST,now).commit()){
    for(int candidate:oldest){
     if(connected!=this || observed.get((int)id)!=null || !ready(this))break;
     manager(this).cancel(candidate);
     removed++;
    }
   }
   Diagnostics.log(this,source,"兩次未確認，原有 "+active.size()+" / "+limit+" 則，要求移除舊預覽 "+removed+" 則");
  }
  worker.schedule(()->{
   try{
    if(connected==this && mayRetry(s,id))submit(s,source,id,preview,latest,true);
    else Diagnostics.log(this,source,"已收到、移除或狀態變更，略過補送");
   }catch(RuntimeException ex){Diagnostics.log(this,source,"補送中止 "+ex.getClass().getSimpleName());}
  },removed>0?350:0,TimeUnit.MILLISECONDS);
 }
 void submit(StatusBarNotification s,String source,long id,Notification preview,boolean latest,boolean retry){
  if(connected!=this || History.get(this).item(id)==null)return;
  try{
   if(!ready(this)){Diagnostics.log(this,source,"通知權限或頻道關閉");return;}
   String before=PreviewTray.status(this);
   if(retry && !mayRetry(s,id))return;
   manager(this).notify((int)id,preview);
   getSharedPreferences("ui",0).edit().putLong("posted"+source,System.currentTimeMillis()).apply();
   Diagnostics.log(this,source,(retry?"補送一次":"已請求發送")+"，送出前"+before);
   if(History.get(this).item(id)==null){manager(this).cancel((int)id);return;}
  }catch(RuntimeException ex){
   Diagnostics.log(this,source,"發送失敗 "+PreviewTray.status(this)+" "+ex.getClass().getSimpleName());
   if(ex instanceof SecurityException)return;
  }
  verify(s,source,id,preview,latest,retry,false);
 }
 void verify(StatusBarNotification s,String source,long id,Notification preview,boolean latest,boolean retry,boolean second){
  if(worker.isShutdown())return;
  worker.schedule(()->{
   if(connected!=this)return;
   try{
    if(History.get(this).item(id)==null)return;
    Set<Integer> tray=PreviewTray.ids(this);
    boolean active=tray.contains((int)id);
    String count="，預覽 "+tray.size()+" / "+PreviewTray.limit(this)+" 則";
    if(tray.size()>PreviewTray.limit(this)){
     PreviewTray.trim(this,null);
     active=previewActive(id);
    }
    Boolean seen=observed.get((int)id);
    boolean eligible=second && !active && latest && !retry && seen==null && sameOriginal(s);
    switch(DeliveryPolicy.decide(active,Boolean.FALSE.equals(seen),seen!=null,second,retry,eligible)){
     case CONFIRM:
      getSharedPreferences("ui",0).edit().putLong("confirmed"+source,System.currentTimeMillis()).apply();
      Diagnostics.log(this,source,(retry && preview!=null?"補送後已確認":"已確認系統有效通知")+count);
      if(latest && shouldHide(s,source) && ready(this) && sameOriginal(s) && connected==this
           && !Boolean.FALSE.equals(observed.get((int)id)) && previewActive(id)){
       cancelNotification(s.getKey());
       Diagnostics.log(this,source,"已要求隱藏原通知");
      }
      break;
     case WAIT: verify(s,source,id,preview,latest,retry,true);break;
     case RETRY:
      if(preview!=null)recover(s,source,id,preview,latest);
      break;
     default: Diagnostics.log(this,source,(retry && preview!=null?"補送後仍未確認或已移除":"未確認或已移除")+"，未隱藏原通知"+count);
    }
   }catch(RuntimeException e){Diagnostics.log(this,source,"確認異常 "+e.getClass().getSimpleName());}
  },second?1200:350,TimeUnit.MILLISECONDS);
 }
 boolean save(StatusBarNotification incoming,String source,String key,String title,String body,long time,android.graphics.drawable.Icon senderIcon,android.graphics.drawable.Icon largeIcon,boolean earlier,Set<Long> used,boolean restore,String route,String sender,String message,Bundle entry,boolean single,String nativeId,int square){
  Notification original=incoming.getNotification();
  PendingIntent target=original.contentIntent;
  String label="【"+source+"】"+title;
  History history=History.get(this);
  String sub=str(original.extras.getCharSequence(Notification.EXTRA_SUB_TEXT));
  String room=str(original.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
  String roomName=sub.isEmpty()||sub.equals(title)?room:sub;
  if(roomName.equals(title)||roomName.equals(source))roomName="";
  List<Long> evicted=new ArrayList<>();
  long id=history.add(key,label,body,time,roomName,earlier,used,entry==null?1:2,evicted,nativeId,square,restore);
  for(long expired:evicted){links.remove(expired);manager(this).cancel((int)expired);}
  boolean fresh=id>=0;
  if(!fresh && nativeId!=null)id=history.idForNative(nativeId);
  if(!fresh && id<0)id=history.idForToken(key);
  if(id<0)return false;
  String pkg=source.equals("LINE")?"jp.naver.line.android":"com.gworks.oneapp.works";
  if(target!=null && !pkg.equals(target.getCreatorPackage()))target=null;
  if(target!=null){
   links.put(id,target);
   if(route!=null)history.rememberRoute(id,route);
  }
  boolean thumbnailAdded=Attachment.capture(this,id,entry,original,single,pkg);
  if(!fresh){
   if(thumbnailAdded)getSharedPreferences("ui",0).edit().putLong("historyRevision",SystemClock.elapsedRealtimeNanos()).apply();
   if(!roomName.isEmpty())history.fillRoomName(id,roomName);
   if(!restore && !earlier && shouldHide(incoming,source))
    verify(incoming,source,id,null,true,true,false);
   return false;
  }
  Avatar avatar=Avatar.read(this,senderIcon,"傳送者頭像");
  if(avatar==null)avatar=Avatar.read(this,largeIcon,"通知圖示");
  if(avatar!=null)avatar.store(this,id);
  getSharedPreferences("ui",0).edit().putLong("last",id).putLong("historyRevision",SystemClock.elapsedRealtimeNanos()).apply();
  if(restore && !previewActive(id)){Diagnostics.log(this,source,"補讀紀錄，未重新推播");return false;}
  if(!ready(this)){Diagnostics.log(this,source,"通知權限或頻道關閉");return false;}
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
  submit(incoming,source,id,preview,!earlier && !restore,false);
  return true;
 }
}
