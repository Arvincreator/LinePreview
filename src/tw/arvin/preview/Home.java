package tw.arvin.preview;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Home extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
 LinearLayout root; ListView list; SharedPreferences prefs;
 int ink=0xfff6f6f5,accent=0xffe0e1e2;
 int dp(float n){return Math.round(getResources().getDisplayMetrics().density*n);}
 TextView text(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(ink);if(bold)t.setTypeface(Typeface.DEFAULT,1);return t;}
 void launch(Intent i){try{startActivity(i);}catch(ActivityNotFoundException ex){Toast.makeText(this,"請從手機設定開啟此項目",0).show();}}
 Button button(LinearLayout parent,String label,View.OnClickListener click){Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);b.setMinWidth(dp(48));b.setMinimumWidth(dp(48));b.setPadding(dp(8),0,dp(8),0);b.setText(label);b.setTextColor(accent);b.setOnClickListener(click);parent.addView(b);return b;}
 public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("ui",0);
 root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.BLACK);
 root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(18)+i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),dp(18)+i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});setContentView(root);
 LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(0,dp(14),0,dp(8));root.addView(bar);
 heading=text("訊息預覽",30,true);bar.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
 selectButton=button(bar,"選取",v->setSelecting(!selecting));
 clearButton=button(bar,"清除",v->{if(selecting){confirmSelected();return;}new AlertDialog.Builder(this).setMessage("清除本機所有預覽紀錄與預覽通知？").setNegativeButton("取消",null).setPositiveButton("清除",(d,w)->{Listener.links.evictAll();History.get(this).clear();Listener.manager(this).cancelAll();refresh();}).show();});
 Button gear=button(bar,"⚙",v->showSettings());gear.setContentDescription("通知設定");gear.setTextSize(24);
 updateSlot=new LinearLayout(this);updateSlot.setOrientation(1);root.addView(updateSlot);
 sponsorButton(updateSlot,true);
 list=new HistoryList();list.setDivider(null);root.addView(list);
 list.setOnItemLongClickListener((parent,view,position,itemId)->{Object item=parent.getItemAtPosition(position);if(!(item instanceof String[]))return false;if(selecting)return true;((HistoryList)list).ignoreSwipe();startActivity(Preview.intent(this,Long.parseLong(((String[])item)[3])));return true;});
 list.setOnItemClickListener((parent,view,position,itemId)->{
  Object item=parent.getItemAtPosition(position);
  if(item instanceof String[]){
   String[] row=(String[])item;
   if(selecting){long id=Long.parseLong(row[3]);if(!selected.remove(id))selected.add(id);updateSelection();feed.notifyDataSetChanged();}
   else openChat(row);
  }
 });
  if(!prefs.contains("guideStep")){
   boolean existing=false;
   try{
    android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
    existing=info.firstInstallTime<info.lastUpdateTime;
   }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
   prefs.edit().putInt("guideStep",existing?-1:0).apply();
  }
  if(state!=null && state.getBoolean("selecting")){
   selecting=true;
   long[] ids=state.getLongArray("selected");
   if(ids!=null)for(long id:ids)selected.add(id);
   updateSelection();
  }
  Updates.start(this);updateIntent(getIntent());
  int pending=prefs.getInt("guideStep",-1);
  if(state!=null && state.getBoolean("panel")){
   replay=state.getBoolean("replay");int saved=state.getInt("step",-1);
   if(saved<0)showSettings();else showGuide(saved);
  }else if(pending>=0)showGuide(pending);
 }
 ScrollView overlay;
 TextView accessStatus,notifyStatus;
 int step=-1;
 boolean replay;
 static final int LIME=0xffb4f44c, BLUE=0xff80b7ff;
 protected void onSaveInstanceState(Bundle out){
  long[] ids=new long[selected.size()];int n=0;for(long id:selected)ids[n++]=id;
  out.putLongArray("selected",ids);out.putBoolean("selecting",selecting);
  super.onSaveInstanceState(out);out.putBoolean("panel",overlay!=null);
  out.putInt("step",step);out.putBoolean("replay",replay);
 }
 LinearLayout page(String title){
  if(overlay!=null)root.removeView(overlay);
  accessStatus=null;notifyStatus=null;
  for(int i=0;i<root.getChildCount();i++)root.getChildAt(i).setVisibility(View.GONE);
  overlay=new ScrollView(this);root.addView(overlay);
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(0,dp(16),0,dp(24));overlay.addView(panel);
  panel.addView(text(title,30,true));return panel;
 }
 LinearLayout card(LinearLayout panel,String title){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(14),dp(16),dp(14));
  box.setBackground(shape(0xff14171a,0xff303438,18));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);panel.addView(box,lp);
  box.addView(text(title,18,true));return box;
 }
 void note(LinearLayout box,String message){
  TextView label=text(message,15,false);label.setTextColor(0xffc8cbd0);label.setPadding(0,dp(6),0,dp(6));box.addView(label);
 }
 Button action(LinearLayout box,String label,boolean primary,View.OnClickListener click){
  Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextSize(15);b.setTypeface(Typeface.DEFAULT,1);
  b.setTextColor(primary?Color.BLACK:ink);b.setMinHeight(dp(48));b.setPadding(dp(14),dp(6),dp(14),dp(6));
  b.setBackgroundTintList(null);b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x40888888),
   shape(primary?LIME:0xff292f36,primary?LIME:0xff68707b,12),null));
  b.setOnClickListener(click);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);box.addView(b,lp);return b;
 }
 void permissions(LinearLayout panel){
  LinearLayout box=card(panel,"通知存取權");
  accessStatus=text("",14,true);box.addView(accessStatus);note(box,"允許讀取 LINE 與 LINE WORKS 的新通知，才能建立逐則預覽。");
  action(box,"設定通知存取權",false,v->launch(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
  box=card(panel,"預覽通知");
  notifyStatus=text("",14,true);box.addView(notifyStatus);note(box,"在手機通知列顯示每一則預覽。");
  action(box,"設定預覽通知",false,v->{
   if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0 && !prefs.getBoolean("asked",false)){
    prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
   }else if(Listener.manager(this).areNotificationsEnabled()){
    launch(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,Listener.CHANNEL));
   }else launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
  });updatePermissions();
 }
 void toggle(LinearLayout box,String label,String key,int color){
  Switch sw=new Switch(this);sw.setText(label);sw.setTextColor(color);sw.setMinHeight(dp(52));sw.setSwitchPadding(dp(8));
  sw.setChecked(prefs.getBoolean(key,false));box.addView(sw);sw.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(key,on).apply());
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);updateIntent(i);}
 void updateIntent(Intent i){if("tw.arvin.preview.CHECK_UPDATE".equals(i.getAction())){i.setAction(null);Updates.manual(this);}}
 void readNotice(String title,int resource){
  try(java.util.Scanner scanner=new java.util.Scanner(getResources().openRawResource(resource),"UTF-8")){
   String content=scanner.useDelimiter("\\A").next();
   new AlertDialog.Builder(this).setTitle(title).setMessage(content).setPositiveButton("關閉",null).show();
  }
 }
 void showSettings(){
  step=-1;replay=false;LinearLayout panel=page("通知設定");
  permissions(panel);
  LinearLayout box=card(panel,"隱藏原通知");
  note(box,"開啟後會收起原通知，桌面圖示的數字也可能消失。想保留 LINE 的角標，請關閉下方的 LINE 開關。");
  toggle(box,"LINE","hide",LIME);toggle(box,"LINE WORKS","hideWorks",BLUE);
  box=card(panel,"使用說明");action(box,"重看使用導覽",false,v->{replay=true;showGuide(0);});
  note(box,"若接收經常中斷，可到 App 資訊檢查電池設定。");
  action(box,"開啟 App 資訊",false,v->launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
  box=card(panel,"關於與更新");
  action(box,"檢查更新",false,v->Updates.manual(this));
  action(box,"免責聲明",false,v->readNotice("免責聲明",R.raw.disclaimer));
  action(box,"版權聲明",false,v->readNotice("版權聲明",R.raw.copyright_notice));
  action(box,"隱私權聲明",false,v->readNotice("隱私權聲明",R.raw.privacy));
  box=card(panel,"支持開發者");
  sponsorButton(box,false);
  action(panel,"完成設定",true,v->home());
 }
 void sponsorButton(LinearLayout box,boolean primary){
  action(box,"☕ 請 Arvin 喝杯咖啡 ↗",primary,v->{
   Uri page=Uri.parse("https://buymeacoffee.com/arvincreator");
   try{startActivity(new Intent(Intent.ACTION_VIEW,page).addCategory(Intent.CATEGORY_BROWSABLE));}
   catch(ActivityNotFoundException ex){new AlertDialog.Builder(this).setTitle("無法開啟贊助頁").setMessage(page.toString())
    .setNegativeButton("關閉",null).setPositiveButton("複製連結",(dialog,which)->getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("贊助連結",page.toString()))).show();}
  });
 }
 void home(){
  if(overlay!=null)root.removeView(overlay);overlay=null;accessStatus=null;notifyStatus=null;step=-1;replay=false;
  for(int i=0;i<root.getChildCount();i++)root.getChildAt(i).setVisibility(View.VISIBLE);
  refresh();
 }
 void finishGuide(){
  if(replay){showSettings();return;}
  prefs.edit().putInt("guideStep",-1).apply();home();
 }
 void showGuide(int index){
  step=index;if(!replay)prefs.edit().putInt("guideStep",index).apply();
  LinearLayout panel=page("使用導覽");
  TextView progress=text("步驟 "+(index+1)+" / 3",14,true);progress.setTextColor(LIME);progress.setPadding(0,dp(12),0,0);panel.addView(progress);
  if(index==0){
   LinearLayout box=card(panel,"一眼分辨訊息來源");
   note(box,"每則新訊息都會獨立顯示。左側綠線代表 LINE，藍線代表 LINE WORKS。");
   sample(box,"LINE","家人","晚餐見！",LIME);sample(box,"LINE WORKS","專案小組","明天十點開會",BLUE);
   note(box,"以上為示範訊息。你的預覽只保存在這支手機，最多 300 則。");
  }else if(index==1){permissions(panel);}
  else{
   LinearLayout box=card(panel,"試收第一則訊息");
   note(box,"在 LINE 或 LINE WORKS 開啟通知及訊息內容預覽，回到手機主畫面，再請朋友傳一則新訊息。");
   box=card(panel,"長按預覽，點一下進聊天室");
   note(box,"長按首頁訊息，或展開通知後按「預覽」，即可閱讀通知所含的完整文字。點一下訊息可開啟原聊天室。想保留桌面角標，請保留原通知。");
  }
  action(panel,index==2?(replay?"回到設定":"開始使用"):"下一步",true,v->{if(index==2)finishGuide();else showGuide(index+1);});
  if(index>0)action(panel,"上一步",false,v->showGuide(index-1));
  if(index<2)action(panel,replay?"結束導覽":"跳過導覽",false,v->finishGuide());
 }
 void sample(LinearLayout box,String source,String title,String message,int color){
  LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);box.addView(line,lp);
  View stripe=new View(this);stripe.setBackground(shape(color,0,3));line.addView(stripe,new LinearLayout.LayoutParams(dp(4),-1));
  LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(10),0,0,0);line.addView(content);
  TextView tag=text(source,12,true);tag.setTextColor(color);content.addView(tag);content.addView(text(title,17,true));content.addView(text(message,15,false));
 }
 @Override public void onBackPressed(){
  if(overlay==null){if(selecting)setSelecting(false);else super.onBackPressed();return;}
  if(step>0)showGuide(step-1);else if(step==0)finishGuide();else home();
 }
 private void openChat(String[] row){
  long id=Long.parseLong(row[3]);
  String pkg=row[0].startsWith("【LINE WORKS】")?"com.gworks.oneapp.works":"jp.naver.line.android";
  PendingIntent target=Listener.links.get(id);
  if(target==null){
   for(android.service.notification.StatusBarNotification item:Listener.manager(this).getActiveNotifications()){
    if(item.getId()==(int)id){target=item.getNotification().contentIntent;break;}
   }
  }
  if(target!=null && pkg.equals(target.getCreatorPackage())){
   try{
    ActivityOptions opts=ActivityOptions.makeBasic();
    if(Build.VERSION.SDK_INT>=34)opts.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
    target.send(this,0,null,null,null,null,opts.toBundle());
    return;
   }catch(PendingIntent.CanceledException | SecurityException ignored){Listener.links.remove(id);}
  }
  String name=pkg.equals("jp.naver.line.android")?"LINE":"LINE WORKS";
  new AlertDialog.Builder(this).setMessage("這則訊息的聊天室連結已失效，或原通知沒有提供連結。")
   .setNegativeButton("留在預覽",null).setPositiveButton("開啟 "+name,(dialog,which)->{
    Intent app=getPackageManager().getLaunchIntentForPackage(pkg);
    if(app!=null)launch(app);else Toast.makeText(this,"無法開啟 "+name,Toast.LENGTH_SHORT).show();
   }).show();
 }
 boolean visible;
 LinearLayout updateSlot;
 String bannerTag;
 final Runnable checkAfterDelay=()->Updates.foreground(this);
 void armReminder(){
  updateSlot.removeCallbacks(checkAfterDelay);
  long delay=Updates.remaining(this);
  if(visible && delay>0)updateSlot.postDelayed(checkAfterDelay,delay);
 }
 void showUpdate(String tag){
  if(java.util.Objects.equals(tag,bannerTag))return;
  bannerTag=tag;updateSlot.removeAllViews();
  if(tag==null){sponsorButton(updateSlot,true);return;}
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
  row.setPadding(dp(10),dp(4),dp(4),dp(4));row.setBackground(shape(0xff20251b,LIME,12));updateSlot.addView(row);
  row.addView(text("有新版本 "+tag,15,true),new LinearLayout.LayoutParams(0,-2,1));
  button(row,"更新",v->Updates.install(this,tag)).setTextColor(LIME);
  button(row,"稍候",v->{Updates.snooze(this);showUpdate(null);armReminder();});
 }
 protected void onStart(){super.onStart();visible=true;armReminder();Updates.foreground(this);}
 protected void onStop(){visible=false;updateSlot.removeCallbacks(checkAfterDelay);super.onStop();}
 protected void onResume(){super.onResume();prefs.registerOnSharedPreferenceChangeListener(this);refresh();}
 protected void onPause(){prefs.unregisterOnSharedPreferenceChangeListener(this);super.onPause();}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);refresh();}
 public void onSharedPreferenceChanged(SharedPreferences s,String k){if("last".equals(k))refresh();}
 void updatePermissions(){
  if(accessStatus==null || notifyStatus==null)return;
  status(accessStatus,Listener.manager(this).isNotificationListenerAccessGranted(new ComponentName(this,Listener.class)));
  status(notifyStatus,Listener.ready(this));
 }
 void status(TextView label,boolean enabled){
  label.setText(enabled?"● 已開啟":"○ 尚未開啟");label.setTextColor(enabled?LIME:0xffffc382);label.setPadding(0,dp(4),0,0);
 }
 final ArrayList<Object> entries=new ArrayList<>();
 final SimpleDateFormat day=new SimpleDateFormat("yyyy/MM/dd",Locale.TAIWAN);
 final SimpleDateFormat clock=new SimpleDateFormat("HH:mm",Locale.TAIWAN);
 Feed feed;
 TextView heading;
 Button selectButton,clearButton;
 boolean selecting;
 final Set<Long> selected=new HashSet<>();
 void updateSelection(){
  heading.setText(selecting?"已選 "+selected.size():"訊息預覽");
  selectButton.setText(selecting?"取消":"選取");
  clearButton.setEnabled(!selecting || !selected.isEmpty());
 }
 void setSelecting(boolean enable){
  selecting=enable;selected.clear();updateSelection();refresh();
 }
 void confirmSelected(){
  Set<Long> ids=new HashSet<>(selected);
  if(ids.isEmpty())return;
  new AlertDialog.Builder(this).setMessage("清除所選的 "+ids.size()+" 筆預覽紀錄與通知？")
   .setNegativeButton("取消",null).setPositiveButton("清除",(dialog,which)->removeRecords(ids)).show();
 }
 void removeRecords(Set<Long> ids){
  History.get(this).remove(ids);
  for(long id:ids){Listener.links.remove(id);Listener.manager(this).cancel((int)id);}
  setSelecting(false);
 }
 class HistoryList extends ListView {
  float downX,downY;
  Long touchedId;
  View touchedRow;
  boolean swiping;
  final int slop;
  HistoryList(){super(Home.this);slop=ViewConfiguration.get(Home.this).getScaledTouchSlop();}
  void ignoreSwipe(){touchedId=null;}
  @Override public boolean dispatchTouchEvent(MotionEvent event){
   int action=event.getActionMasked();
   float x=event.getX(),y=event.getY();
   if(action==MotionEvent.ACTION_DOWN){
    downX=x;downY=y;swiping=false;touchedId=null;
    int pos=pointToPosition((int)x,(int)y);
    touchedRow=getChildAt(pos-getFirstVisiblePosition());
    if(!selecting && touchedRow!=null && touchedRow.getTag() instanceof Long)touchedId=(Long)touchedRow.getTag();
   }
   if(action==MotionEvent.ACTION_POINTER_DOWN)touchedId=null;
   float left=downX-x,vertical=Math.abs(y-downY);
   if(action==MotionEvent.ACTION_MOVE && touchedId!=null && !swiping){
    if(vertical>slop && vertical>=left || left < -slop)touchedId=null;
    else if(left>slop && left>vertical*1.5f){
     MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);
     super.dispatchTouchEvent(cancel);cancel.recycle();swiping=true;
    }
   }
   if(swiping){
    if(touchedRow!=null)touchedRow.setTranslationX(-Math.max(0,left));
    if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL){
     if(touchedRow!=null)touchedRow.setTranslationX(0);
     Long id=touchedId;swiping=false;touchedId=null;
     if(action==MotionEvent.ACTION_UP && id!=null && left>=dp(72) && left>vertical*1.5f)
      removeRecords(Collections.singleton(id));
    }
    return true;
   }
   return super.dispatchTouchEvent(event);
  }
 }
 void refresh(){
  updatePermissions();
  entries.clear();String last="";String today=day.format(new Date());
  Set<Long> live=new HashSet<>();
  for(String[] row:History.get(this).recent()){
   if(selecting)live.add(Long.parseLong(row[3]));
   String date=day.format(new Date(Long.parseLong(row[2])));
   if(!last.equals(date)){entries.add(today.equals(date)?"今天":date);last=date;}
   entries.add(row);
  }
  if(selecting){selected.retainAll(live);updateSelection();}
  if(entries.isEmpty())entries.add("尚無訊息。請在右上角設定開啟通知權限。");
  if(feed==null){feed=new Feed();list.setAdapter(feed);}else feed.notifyDataSetChanged();
 }
 GradientDrawable shape(int fill,int stroke,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));
  if(stroke!=0)d.setStroke(dp(1),stroke);return d;
 }
 class Feed extends BaseAdapter{
  public int getCount(){return entries.size();}
  public Object getItem(int i){return entries.get(i);}
  public long getItemId(int i){return i;}
  public boolean areAllItemsEnabled(){return false;}
  public boolean isEnabled(int i){return entries.get(i) instanceof String[];}
  public View getView(int i,View reuse,ViewGroup parent){
   Object item=getItem(i);
   if(item instanceof String){
    TextView header=text((String)item,18,true);header.setPadding(0,dp(18),0,dp(6));return header;
   }
   String[] row=(String[])item;
   boolean works=row[0].startsWith("【LINE WORKS】");
   String source=works?"LINE WORKS":"LINE";
   String prefix="【"+source+"】";
   String name=row[0].startsWith(prefix)?row[0].substring(prefix.length()):row[0];
   LinearLayout outer=new LinearLayout(Home.this);outer.setOrientation(1);
   LinearLayout line=new LinearLayout(Home.this);line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(0,dp(14),0,dp(14));outer.addView(line);
   View strip=new View(Home.this);strip.setBackground(shape(works?0xff3691ff:0xffb4f44c,0,3));line.addView(strip,new LinearLayout.LayoutParams(dp(5),-1));
   long id=Long.parseLong(row[3]);outer.setTag(id);
   if(selecting){
    CheckBox mark=new CheckBox(Home.this);mark.setClickable(false);mark.setFocusable(false);mark.setChecked(selected.contains(id));
    line.addView(mark);
   }
   String avatarLabel=Avatar.show(Home.this,line,Long.parseLong(row[3]),row[0],row[4]);
   LinearLayout main=new LinearLayout(Home.this);main.setOrientation(1);main.setPadding(dp(13),0,dp(4),0);line.addView(main,new LinearLayout.LayoutParams(0,-2,1));
   LinearLayout top=new LinearLayout(Home.this);top.setGravity(Gravity.CENTER_VERTICAL);main.addView(top);
   String tagLabel=source;
   if(!avatarLabel.isEmpty()){
    String separator=!works?"．":" · ";
    tagLabel+=separator+avatarLabel;
   }
   TextView tag=text(tagLabel,11,true);tag.setPadding(dp(7),dp(1),dp(7),dp(1));tag.setBackground(shape(Color.BLACK,0xff9c9ea2,5));top.addView(tag);
   top.addView(new View(Home.this),new LinearLayout.LayoutParams(0,1,1));
   TextView time=text(clock.format(new Date(Long.parseLong(row[2]))),13,false);time.setTextColor(0xffc2c3c7);top.addView(time);
   TextView title=text(name,19,true);title.setPadding(0,dp(4),0,0);main.addView(title);
   TextView body=text(row[1],16,false);body.setTextColor(0xffdedee0);main.addView(body);
   TextView arrow=text("›",21,false);arrow.setTextColor(0xffaaacaf);line.addView(arrow);
   View divider=new View(Home.this);divider.setBackgroundColor(0xff303033);outer.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));return outer;
  }
 }
}
