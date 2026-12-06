package tw.arvin.preview;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class Updates extends JobService {
 static final String REPO="Arvincreator/LinePreview";
 static final ExecutorService queue=Executors.newSingleThreadExecutor();
 static final long HOUR=3600000L;
 static String installed(Context c) throws Exception{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}
 static boolean newer(String tag,String local){
  if(!tag.matches("v[0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6}"))return false;
  String[] a=tag.substring(1).split("\\."),b=local.split("-",2)[0].split("\\.");
  for(int i=0;i<3;i++){int delta=Integer.parseInt(a[i])-Integer.parseInt(b[i]);if(delta!=0)return delta>0;}return local.contains("-");
 }
 static NotificationManager ensureUpdateChannel(Context c){
  NotificationManager manager=c.getSystemService(NotificationManager.class);
  NotificationChannel channel=manager.getNotificationChannel("updates");
  String name="版本更新通知";
  if(channel==null){
   manager.createNotificationChannel(new NotificationChannel("updates",name,NotificationManager.IMPORTANCE_DEFAULT));
  }else if(!name.contentEquals(channel.getName())){
   channel.setName(name);
   manager.createNotificationChannel(channel);
  }
  return manager;
 }
 static void start(Context c){
  ensureUpdateChannel(c);
  Context app=c.getApplicationContext();
  JobScheduler scheduler=app.getSystemService(JobScheduler.class);
  if(scheduler.getPendingJob(395)==null)scheduler.schedule(new JobInfo.Builder(395,new ComponentName(app,Updates.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(12*HOUR).setPersisted(true).build());

 }
 public boolean onStartJob(JobParameters p){queue.execute(()->{check(this,null,false);jobFinished(p,false);});return true;}
 public boolean onStopJob(JobParameters p){return true;}
 static HttpURLConnection connection(String address)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL(address).openConnection();h.setConnectTimeout(12000);h.setReadTimeout(20000);h.setRequestProperty("User-Agent","LinePreview-Android");return h;
 }
 static void loadNotes(Home home,String tag,android.widget.TextView view){
  queue.execute(()->{
   String notes="";
   try{
    HttpURLConnection h=connection("https://raw.githubusercontent.com/"+REPO+"/"+tag+"/README.md");
    try(BufferedReader reader=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"))){
     String line;boolean section=false;StringBuilder content=new StringBuilder();
     while((line=reader.readLine())!=null){
      if(line.startsWith("#")){
       if(section)break;
       section=line.trim().equals("### "+tag.substring(1));
      }else if(section && !line.trim().isEmpty() && content.length()<1800){
       if(content.length()>0)content.append("\n");
       content.append(line.replaceFirst("^- ","• "));
      }
     }
     notes=content.toString();
    }finally{h.disconnect();}
   }catch(Exception ignored){}
   final String result=notes;
   home.runOnUiThread(()->{
    if(home.isDestroyed())return;
    view.setText(result.isEmpty()?"暫時無法顯示本版說明，可點下方查看完整更新歷程。":result);
    if(result.isEmpty())view.setTag(null);
   });
  });
 }
 static long remaining(Context c){
  return c.getSharedPreferences("updates",0).getLong("snoozeUntil",0)-System.currentTimeMillis();
 }
 static void snooze(Home a){
  long delay=48*HOUR;
  a.getSharedPreferences("updates",0).edit().putLong("snoozeUntil",System.currentTimeMillis()+delay).remove("notified").apply();
  a.getSystemService(NotificationManager.class).cancel("updates",1);
  a.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(396,new ComponentName(a,Updates.class))
   .setMinimumLatency(delay).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
 }
 static void manual(Home a){queue.execute(()->check(a.getApplicationContext(),a,true));}
 static void foreground(Home a){queue.execute(()->check(a.getApplicationContext(),a,false));}
 static void check(Context c,Home a,boolean manual){
  android.content.SharedPreferences prefs=c.getSharedPreferences("updates",0);
  if(!manual && remaining(c)>0)return;
  if(a==null && System.currentTimeMillis()-prefs.getLong("last",0)<HOUR)return;
  try{
   HttpURLConnection h=connection("https://api.github.com/repos/"+REPO+"/releases/latest");
   JSONObject release;
   try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>1024*1024)throw new IOException();out.write(buf,0,n);}
    release=new JSONObject(out.toString("UTF-8"));
   }finally{h.disconnect();}
   String tag=release.getString("tag_name");
   boolean update=newer(tag,installed(c));
   if(update){String name="LinePreview-"+tag.substring(1)+".apk";boolean found=false;
    JSONArray assets=release.getJSONArray("assets");for(int i=0;i<assets.length();i++)if(name.equals(assets.getJSONObject(i).optString("name")))found=true;
    if(!found)throw new IOException();}
   prefs.edit().putLong("last",System.currentTimeMillis()).apply();
   if(a!=null){a.runOnUiThread(()->{if(a.visible && !a.isFinishing() && !a.isDestroyed()){
     if(!manual && remaining(c)>0)return;
     if(update && manual && a.overlay!=null)a.home();
     a.showUpdate(update?tag:null);
     if(manual && !update)message(a,"目前已是最新版本");
    }});}
   else if(update && remaining(c)<=0 && !tag.equals(prefs.getString("notified",""))){
    NotificationManager m=ensureUpdateChannel(c);
    if(m.areNotificationsEnabled()&&m.getNotificationChannel("updates").getImportance()>0){
     Intent i=new Intent(c,Home.class).setAction("tw.arvin.preview.CHECK_UPDATE");
     PendingIntent pi=PendingIntent.getActivity(c,91,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
     m.notify("updates",1,new Notification.Builder(c,"updates").setSmallIcon(R.drawable.bubble).setContentTitle("有新版本 "+tag).setContentText("點選以查看及安裝更新").setContentIntent(pi).setAutoCancel(true).build());
     prefs.edit().putString("notified",tag).apply();}
   }
  }catch(Exception ex){if(manual && a!=null)a.runOnUiThread(()->message(a,"暫時無法取得版本資訊，請稍後再試。"));}
 }
 static void message(Context c,String s){android.widget.Toast.makeText(c,s,android.widget.Toast.LENGTH_LONG).show();}
 static void install(Home a,String tag){
  if(!a.getPackageManager().canRequestPackageInstalls()){
   message(a,"請允許此來源安裝，返回後再按「更新」。");
   a.launch(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())));return;
  }
  message(a,"正在下載並檢查更新");queue.execute(()->download(a,tag));
 }
 static void download(Home a,String tag){
  File temp=null;
  try{
   String name="LinePreview-"+tag.substring(1)+".apk";
   HttpURLConnection h=connection("https://github.com/"+REPO+"/releases/download/"+tag+"/"+name);
   temp=File.createTempFile("preview-",".part",a.getCacheDir());
   try(InputStream in=h.getInputStream();FileOutputStream out=new FileOutputStream(temp)){byte[] buf=new byte[16384];int n,total=0;while((n=in.read(buf))!=-1){total+=n;if(total>32*1024*1024)throw new IOException();out.write(buf,0,n);}}finally{h.disconnect();}
   android.content.pm.PackageManager pm=a.getPackageManager();
   android.content.pm.PackageInfo apk=pm.getPackageArchiveInfo(temp.getPath(),android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES), self=pm.getPackageInfo(a.getPackageName(),android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES);
   if(apk==null||!self.packageName.equals(apk.packageName)||!tag.equals("v"+apk.versionName)||apk.getLongVersionCode()<=self.getLongVersionCode()||!java.util.Arrays.equals(apk.signingInfo.getApkContentsSigners(),self.signingInfo.getApkContentsSigners()))throw new IOException();
   File target=new File(a.getCacheDir(),name);if(!temp.renameTo(target))throw new IOException();
   Uri uri=new Uri.Builder().scheme("content").authority(a.getPackageName()+".updates").appendPath(name).build();
   a.runOnUiThread(()->{if(!a.isDestroyed()&&!a.isFinishing())a.launch(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));});
  }catch(Exception ex){a.runOnUiThread(()->message(a,"無法下載或驗證此更新，請稍後再試。"));}finally{if(temp!=null)temp.delete();}
 }
}
