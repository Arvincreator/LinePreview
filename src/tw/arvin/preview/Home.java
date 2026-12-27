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
 EditText searchField;
 Button searchButton;
 boolean searching;
 LinearLayout root; ListView list; SharedPreferences prefs;
 int ink=0xfff6f6f5,accent=0xffe0e1e2;
 boolean hintPlayed;
 View hint;
 FrameLayout tour;
 final Runnable introduceSwipe=this::introduceSwipe;
 SwipeRow firstMessage(){
  for(int i=0;i<list.getChildCount();i++)if(list.getChildAt(i) instanceof SwipeRow)return (SwipeRow)list.getChildAt(i);
  return null;
 }
 void stopHint(){
  if(hint!=null){hint.animate().cancel();hint.setTranslationX(0);hint=null;}
 }
 void introduceSwipe(){
  if(!visible || overlay!=null || selecting || searching || tour!=null || isFinishing())return;
  if(!prefs.getBoolean("swipeTourSeen",false)){showTour(false);return;}
  SwipeRow row=firstMessage();
  if(row==null || hintPlayed || !android.animation.ValueAnimator.areAnimatorsEnabled())return;
  hintPlayed=true;hint=row.front;
  final View front=hint;
  front.animate().translationX(-dp(52)).setDuration(240).withEndAction(()->{
   if(hint==front)front.animate().translationX(0).setDuration(460)
    .setInterpolator(new android.view.animation.OvershootInterpolator(0.65f)).withEndAction(()->{if(hint==front)hint=null;}).start();
  }).start();
 }
 void showTour(boolean multi){
  FrameLayout screen=findViewById(android.R.id.content);
  if(tour!=null)screen.removeView(tour);
  View focus=multi?selectButton:firstMessage();
  tour=new FrameLayout(this){
   final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
   @Override protected void onDraw(Canvas canvas){
    canvas.save();
    Rect bounds=new Rect();
    if(focus!=null && focus.getGlobalVisibleRect(bounds)){
     int[] xy=new int[2];getLocationOnScreen(xy);bounds.offset(-xy[0],-xy[1]);
     canvas.clipOutRect(bounds);
    }
    paint.setColor(0xcf000000);canvas.drawRect(0,0,getWidth(),getHeight(),paint);canvas.restore();
   }
  };
  tour.setWillNotDraw(false);tour.setClickable(true);screen.addView(tour,new FrameLayout.LayoutParams(-1,-1));
  root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(18),dp(15),dp(18),dp(12));
  card.setBackground(shape(0xff202327,0xff54604c,16));
  FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
  pos.setMargins(dp(18),dp(10),dp(18),root.getPaddingBottom()+dp(12));tour.addView(card,pos);
  TextView title=text(multi?"多筆一起清除":"向左滑動清除",21,true);
  card.addView(title);note(card,multi?"點首頁上方的「選取」，勾選紀錄後再按「清除」。":"向左拖動一筆紀錄會露出垃圾桶。底色會隨距離轉紅。超過卡片一半後放開，卡片會往左滑出並清除；半途放開就會復位。");
  action(card,multi?"完成":"下一步",true,v->{if(multi)finishTour();else showTour(true);});
  if(!multi)button(card,"略過",v->finishTour());
  tour.announceForAccessibility(title.getText());
 }
 void finishTour(){
  if(tour==null)return;
  ((ViewGroup)tour.getParent()).removeView(tour);tour=null;
  root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
  prefs.edit().putBoolean("swipeTourSeen",true).apply();
  list.postDelayed(introduceSwipe,250);
 }
 class SwipeRow extends FrameLayout {
  final View front;
  android.animation.ValueAnimator motion;
  final android.animation.ArgbEvaluator colors=new android.animation.ArgbEvaluator();
  void slideTo(float distance){
   front.setTranslationX(-distance);
   float progress=Math.min(1f,distance/Math.max(1f,getWidth()*0.68f));
   setBackgroundColor((Integer)colors.evaluate(progress,0xffffaba6,0xffff443f));
  }
  void resetSlide(){
   if(motion!=null)motion.cancel();
   front.animate().cancel();slideTo(0);
  }
  void settle(boolean remove,Runnable done){
   float start=Math.max(0,-front.getTranslationX());
   motion=android.animation.ValueAnimator.ofFloat(start,remove?getWidth():0);
   motion.setDuration(remove?205:200);
   motion.setInterpolator(remove?new android.view.animation.AccelerateInterpolator(1.5f):new android.view.animation.DecelerateInterpolator());
   motion.addUpdateListener(animation->slideTo((Float)animation.getAnimatedValue()));
   if(done!=null)motion.addListener(new android.animation.AnimatorListenerAdapter(){
    @Override public void onAnimationEnd(android.animation.Animator animation){done.run();}
   });
   motion.start();
  }
  SwipeRow(View content,long id){
   super(Home.this);front=content;setTag(id);setBackgroundColor(0xffffaba6);
   ImageView trash=new ImageView(Home.this);trash.setImageResource(R.drawable.delete_record);
   FrameLayout.LayoutParams icon=new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.RIGHT|Gravity.CENTER_VERTICAL);
   icon.rightMargin=dp(14);addView(trash,icon);
   front.setBackgroundColor(Color.BLACK);addView(front,new FrameLayout.LayoutParams(-1,-2));
  }
 }
 int dp(float n){return Math.round(getResources().getDisplayMetrics().density*n);}
 TextView text(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(ink);if(bold)t.setTypeface(Typeface.DEFAULT,1);return t;}
 void launch(Intent i){try{startActivity(i);}catch(ActivityNotFoundException ex){Toast.makeText(this,"請從手機設定開啟此項目",0).show();}}
 Button button(LinearLayout parent,String label,View.OnClickListener click){Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);b.setMinWidth(dp(48));b.setMinimumWidth(dp(48));b.setPadding(dp(8),0,dp(8),0);b.setText(label);b.setTextColor(accent);b.setOnClickListener(click);parent.addView(b);return b;}
 public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("ui",0);
 root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.BLACK);
 root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(18)+i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),dp(18)+i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});setContentView(root);
 LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(0,dp(14),0,dp(8));root.addView(bar);
 heading=text("訊息預覽",30,true);bar.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
 heading.setSingleLine(true);
 heading.setAutoSizeTextTypeUniformWithConfiguration(14,30,1,android.util.TypedValue.COMPLEX_UNIT_SP);
 searchButton=button(bar,"搜尋",v->toggleSearch());
 selectButton=button(bar,"選取",v->setSelecting(!selecting));
 clearButton=button(bar,"清除",v->{if(selecting){confirmSelected();return;}new AlertDialog.Builder(this).setMessage("清除本機所有預覽紀錄與預覽通知？").setNegativeButton("取消",null).setPositiveButton("清除",(d,w)->{Listener.links.evictAll();History.get(this).clear();Listener.clearPreviewNotifications(this);refresh();}).show();});
 Button gear=button(bar,"⚙",v->showSettings());gear.setContentDescription("通知設定");gear.setTextSize(24);
 if(state!=null && state.containsKey("coffeeIndex")){coffeeIndex=state.getInt("coffeeIndex");restoreCoffee=true;}
 searchField=new EditText(this);
 searchField.setSingleLine(true);searchField.setTextColor(ink);searchField.setHintTextColor(0xffaaaaaa);
 searchField.setHint("搜尋名稱或訊息內容");searchField.setContentDescription("搜尋通知關鍵字");
 searchField.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
 searching=state!=null && state.getBoolean("searching");
 if(searching)searchField.setText(state.getString("query",""));
 root.addView(searchField);updateSearchControls();
 searchField.addTextChangedListener(new android.text.TextWatcher(){
  public void beforeTextChanged(CharSequence s,int start,int count,int after){}
  public void onTextChanged(CharSequence s,int start,int before,int count){
   if(list!=null){refresh();list.setSelection(0);}
  }
  public void afterTextChanged(android.text.Editable text){}
 });
 updateSlot=new LinearLayout(this);updateSlot.setOrientation(1);root.addView(updateSlot);
 sponsorButton(updateSlot,true);
 list=new HistoryList();list.setDivider(null);root.addView(list);
 list.setOnItemLongClickListener((parent,view,position,itemId)->{
  Object item=parent.getItemAtPosition(position);
  if(!(item instanceof String[]))return false;
  if(!selecting){
   ((HistoryList)list).ignoreSwipe();
   openHistoryItem((String[])item,true);
  }
  return true;
 });
 list.setOnItemClickListener((parent,view,position,itemId)->{
  Object item=parent.getItemAtPosition(position);
  if(item instanceof String[]){
   String[] row=(String[])item;
   if(selecting){long id=Long.parseLong(row[3]);if(!selected.remove(id))selected.add(id);updateSelection();feed.notifyDataSetChanged();}
   else openHistoryItem(row,false);
  }
 });
  if(!prefs.contains("guideStep"))prefs.edit().putBoolean("swipeTourSeen",true).apply();
  if(!prefs.contains("guideStep")){
   boolean existing=false;
   try{
    android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
    existing=info.firstInstallTime<info.lastUpdateTime;
   }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
   prefs.edit().putInt("guideStep",existing?-1:0).apply();
  }
  if(!prefs.getBoolean("soundGuideIntroduced",false)){
   SharedPreferences.Editor editor=prefs.edit().putBoolean("soundGuideIntroduced",true);
   if(prefs.getInt("guideStep",0)<0)editor.putInt("guideStep",1);
   editor.apply();
  }
  if(state!=null && state.getBoolean("selecting")){
   selecting=true;
   long[] ids=state.getLongArray("selected");
   if(ids!=null)for(long id:ids)selected.add(id);
   updateSelection();
  }
  boolean notificationPreview=SHOW_PREVIEW.equals(getIntent().getAction());
  Updates.start(this);updateIntent(getIntent());
  if(!notificationPreview && state!=null && state.containsKey("previewId")){
   long id=state.getLong("previewId");
   root.post(()->{
    if(isDestroyed() || isFinishing())return;
    String[] row=History.get(this).item(id);
    if(row!=null)HistoryPreview.show(this,row,id);
   });
  }
  int pending=prefs.getInt("guideStep",-1);
  if(state!=null && state.getBoolean("panel")){
   replay=state.getBoolean("replay");int saved=state.getInt("step",-1);
   if(saved<0)showSettings();else showGuide(saved);
  }else if(pending>=0)showGuide(pending);
 }
 ScrollView overlay;
 TextView accessStatus,notifyStatus,soundStatus,vibrationStatus;
 int step=-1;
 boolean replay;
 static final int LIME=0xffb4f44c, BLUE=0xff80b7ff;
 void updateSearchControls(){
  searchField.setVisibility(searching?View.VISIBLE:View.GONE);
  searchButton.setText(searching?"收合":"搜尋");
 }
 void toggleSearch(){
  searching=!searching;
  updateSearchControls();
  android.view.inputmethod.InputMethodManager keyboard=getSystemService(android.view.inputmethod.InputMethodManager.class);
  if(searching){
   stopHint();searchField.requestFocus();keyboard.showSoftInput(searchField,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
  }else{
   keyboard.hideSoftInputFromWindow(searchField.getWindowToken(),0);
   searchField.setText("");searchField.clearFocus();
  }
 }
 protected void onSaveInstanceState(Bundle out){
  if(messageCard!=null && messageCard.isShowing())out.putLong("previewId",previewId);
  out.putBoolean("searching",searching);out.putString("query",searchField.getText().toString());
  long[] ids=new long[selected.size()];int n=0;for(long id:selected)ids[n++]=id;
  out.putLongArray("selected",ids);out.putBoolean("selecting",selecting);
  super.onSaveInstanceState(out);out.putInt("coffeeIndex",coffeeIndex);out.putBoolean("panel",overlay!=null);
  out.putInt("step",step);out.putBoolean("replay",replay);
 }
 LinearLayout page(String title){
  if(overlay!=null)root.removeView(overlay);
  accessStatus=null;notifyStatus=null;soundStatus=null;vibrationStatus=null;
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
  diagnostics=text("",14,false);box.addView(diagnostics);
  note(box,"診斷紀錄僅保留最近 120 筆事件，包含時間、來源與狀態，不含聊天室名稱或訊息內容。");
  action(box,"分享通知診斷紀錄",false,v->{
   String report="LINE 訊息預覽 "+testVersion()+" / Android "+Build.VERSION.RELEASE+"\n"+PreviewTray.status(this)+"\n"+diagnostics.getText()+"\n"+prefs.getString("deliveryLog","");
   startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,report),"分享通知診斷紀錄"));
  });
  action(box,"設定通知存取權",false,v->launch(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
  box=card(panel,"預覽通知");
  notifyStatus=text("",14,true);box.addView(notifyStatus);note(box,"在手機通知列顯示每一則預覽。");
  action(box,"設定預覽通知",false,v->{
   if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0 && !prefs.getBoolean("asked",false)){
    prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
   }else if(Listener.manager(this).areNotificationsEnabled()){
    launch(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,Listener.CHANNEL));
   }else launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
  });
  box=card(panel,"聲音和震動");
  LinearLayout indicators=new LinearLayout(this);box.addView(indicators);
  soundStatus=text("",14,true);indicators.addView(soundStatus,new LinearLayout.LayoutParams(0,-2,1));
  vibrationStatus=text("",14,true);indicators.addView(vibrationStatus,new LinearLayout.LayoutParams(0,-2,1));
  note(box,"想收到有聲提醒，請在「逐則訊息預覽」選擇提醒、設定通知音並開啟震動。三星手機也可在 App 通知設定確認「聲音和震動」。手機靜音或勿擾模式仍可能讓提醒保持安靜。");
  action(box,"設定聲音和震動",false,v->{
   Listener.ready(this);
   if(!Listener.manager(this).areNotificationsEnabled()){
    launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
    return;
   }
   launch(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,Listener.CHANNEL));
  });
  updatePermissions();
 }
 void toggle(LinearLayout box,String label,String key,int color){
  Switch sw=new Switch(this);sw.setText(label);sw.setTextColor(color);sw.setMinHeight(dp(52));sw.setSwitchPadding(dp(8));
  sw.setChecked(prefs.getBoolean(key,false));box.addView(sw);sw.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(key,on).apply());
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);updateIntent(i);}
 Dialog messageCard;
 long previewId=-1;
 TextView diagnostics;
 Runnable updateCardBody;
 static final String SHOW_PREVIEW="tw.arvin.preview.SHOW_PREVIEW";
 static final String SHOW_HISTORY="tw.arvin.preview.SHOW_HISTORY";
 void updateIntent(Intent i){
  if(SHOW_PREVIEW.equals(i.getAction())){
   i.setAction(null);
   long id=i.getLongExtra("id",-1);
   root.post(()->{
    if(isFinishing() || isDestroyed())return;
    home();
    String[] row=History.get(this).item(id);
    if(row!=null)HistoryPreview.show(this,row,id);
    else Toast.makeText(this,"這則通知紀錄已清除。",Toast.LENGTH_SHORT).show();
   });
   return;
  }
  if(SHOW_HISTORY.equals(i.getAction())){i.setAction(null);home();return;}
  if("tw.arvin.preview.CHECK_UPDATE".equals(i.getAction())){i.setAction(null);Updates.manual(this);}}
 void readNotice(String title,int resource){
  try(java.util.Scanner scanner=new java.util.Scanner(getResources().openRawResource(resource),"UTF-8")){
   String content=scanner.useDelimiter("\\A").next();
   new AlertDialog.Builder(this).setTitle(title).setMessage(content).setPositiveButton("關閉",null).show();
  }
 }
 static final String UPDATE_NOTICE="更新後，通知紀錄仍會保留，可繼續查看全文。App 重新啟動時會清除暫存在記憶體中的連結，因此部分舊紀錄可能無法再開啟原本的 LINE 或 LINE WORKS 聊天室。這是正常現象。";
 void openHistoryItem(String[] row,boolean longPress){
  boolean previewOnTap=prefs.getBoolean(Listener.TAP_PREVIEW,false);
  boolean showPreview=longPress ? !previewOnTap : previewOnTap;
  long id=Long.parseLong(row[3]);
  if(showPreview)HistoryPreview.show(this,row,id);
  else Chat.open(this,id,row[0]);
 }
 void editLimit(Button button){
  EditText input=new EditText(this);
  input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  input.setText(String.valueOf(PreviewTray.limit(this)));
  input.selectAll();
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("通知列保留則數")
   .setMessage("輸入 1～40，預設 40。調低後會立即移除超過上限的舊預覽，調高不會補回已移除的通知。")
   .setView(input).setPositiveButton("儲存",null).setNegativeButton("取消",null)
   .setNeutralButton("填入預設值",null).create();
  dialog.show();
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->input.setText(String.valueOf(Retention.DEFAULT)));
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   int n=0;
   try{n=Integer.parseInt(input.getText().toString().trim());}catch(NumberFormatException ignored){}
   if(!Retention.valid(n)){input.setError("請輸入 1～40 的整數");return;}
   prefs.edit().putInt(Retention.KEY,n).apply();
   button.setText("保留最近 "+n+" 則　變更");
   dialog.dismiss();
   Context app=getApplicationContext();
   new Thread(()->{
    PreviewTray.trim(app,null);
    Diagnostics.log(app,"設定",PreviewTray.status(app));
   },"preview-limit").start();
  });
 }
 void showSettings(){
  step=-1;replay=false;LinearLayout panel=page("通知設定");
  permissions(panel);
  LinearLayout box=card(panel,"點選通知時");
  note(box,"短按首頁紀錄或搜尋結果，會執行你選的動作，長按則執行另一個動作。首頁立即生效，手機通知列從下一則新通知起套用。");
  RadioGroup modes=new RadioGroup(this);box.addView(modes);
  RadioButton preview=new RadioButton(this);preview.setId(View.generateViewId());preview.setText("先看訊息預覽");modes.addView(preview);
  RadioButton chat=new RadioButton(this);chat.setId(View.generateViewId());chat.setText("直接開啟原聊天室");modes.addView(chat);
  modes.check(prefs.getBoolean(Listener.TAP_PREVIEW,false)?preview.getId():chat.getId());
  modes.setOnCheckedChangeListener((group,id)->prefs.edit().putBoolean(Listener.TAP_PREVIEW,id==preview.getId()).apply());
  box=card(panel,"通知列保留則數");
  note(box,"LINE 與 LINE WORKS 共用上限。預設 40 則。若累積至少 30 則且新預覽發送異常，可能先移除最舊 5 則預覽再補送一次，這項異常清理每 10 分鐘最多一次，App 仍保留最近 300 筆紀錄。");
  action(box,"保留最近 "+PreviewTray.limit(this)+" 則　變更",false,v->editLimit((Button)v));
  box=card(panel,"隱藏原通知");
  note(box,"系統確認預覽通知存在後才收起原通知，未確認時保留原通知，桌面圖示的數字也可能消失。想保留 LINE 的角標，請關閉下方的 LINE 開關。");
  toggle(box,"LINE","hide",LIME);toggle(box,"LINE WORKS","hideWorks",BLUE);
  box=card(panel,"使用說明");action(box,"重看使用導覽",false,v->{replay=true;showGuide(0);});
  note(box,"若接收經常中斷，可到 App 資訊檢查電池設定。");
  action(box,"開啟 App 資訊",false,v->launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
  box=card(panel,"關於與更新");
  note(box,UPDATE_NOTICE);
  action(box,"檢查更新",false,v->Updates.manual(this));
  if("1.7.10-test2".equals(testVersion())){
   action(box,"預覽更新通知列（測試）",false,v->{home();renderUpdate("1.7.10-test2",true);});
  }
  action(box,"免責聲明",false,v->readNotice("免責聲明",R.raw.disclaimer));
  action(box,"版權聲明",false,v->readNotice("版權聲明",R.raw.copyright_notice));
  action(box,"隱私權聲明",false,v->readNotice("隱私權聲明",R.raw.privacy));
  box=card(panel,"贊助開發者");
  sponsorButton(box,false);
  action(panel,"完成設定",true,v->home());
 }
 static final String[] COFFEE_LINES={
  "App 免費，Arvin 的咖啡隨喜 ☕",
  "要請 Arvin 喝杯咖啡嗎？他說好",
  "一杯咖啡，讓 Arvin 從待機變開機",
  "今日贊助品項，一杯續命拿鐵",
  "如果好用值得一杯，我喝冰的 ☕",
  "請 Arvin 喝一杯，他會秒讀秒謝",
  "這裡接受咖啡形式的掌聲 👏",
  "一杯給 Arvin，冰塊也算你的心意",
  "想請客的話，Arvin 的杯子剛好空了",
  "本日隱藏功能，請作者喝咖啡",
  "給Arvin的鼓勵，一杯咖啡應該沒問題吧？",
  "這杯若是你請，第一口就敬你",
  "你的咖啡贊助，Arvin 本人簽收",
  "想請 Arvin 喝拿鐵，可以點這個按鈕",
  "一杯咖啡，就能解鎖作者的笑容",
  "咖啡隨喜，謝意是特大杯",
  "請 Arvin 喝杯美式，謝謝自動加倍",
  "喜歡這個 App？作者可以被請客喔",
  "這杯你請的話，拉花想像成愛心",
  "先請作者喝咖啡，再跟朋友聊是非 ☕"
 };
 int coffeeIndex;
 boolean restoreCoffee;
 Button homeSponsor;
 String sponsorText(){return "贊助開發者："+COFFEE_LINES[coffeeIndex]+" ↗";}
 void rotateSponsor(){
  if(restoreCoffee)restoreCoffee=false;
  else{
   int all=(1<<COFFEE_LINES.length)-1;
   int remaining=prefs.getInt("coffeeRemaining",0)&all;
   if(remaining==0)remaining=all;
   int previous=prefs.getInt("sponsorCopyIndexV2",-1);
   ArrayList<Integer> choices=new ArrayList<>();
   for(int i=0;i<COFFEE_LINES.length;i++){
    if((remaining&(1<<i))!=0 && (remaining!=all || i!=previous))choices.add(i);
   }
   coffeeIndex=choices.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(choices.size()));
   prefs.edit().putInt("sponsorCopyIndexV2",coffeeIndex)
    .putInt("coffeeRemaining",remaining & ~(1<<coffeeIndex)).apply();
  }
  if(homeSponsor!=null)homeSponsor.setText(sponsorText());
 }
 void sponsorButton(LinearLayout box,boolean primary){
  Button coffee=action(box,primary?sponsorText():"贊助開發者：請 Arvin 喝杯咖啡 ↗",primary,v->{
   Uri page=Uri.parse("https://buymeacoffee.com/arvincreator");
   try{startActivity(new Intent(Intent.ACTION_VIEW,page).addCategory(Intent.CATEGORY_BROWSABLE));}
   catch(ActivityNotFoundException ex){new AlertDialog.Builder(this).setTitle("無法開啟贊助頁").setMessage(page.toString())
    .setNegativeButton("關閉",null).setPositiveButton("複製連結",(dialog,which)->getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("贊助連結",page.toString()))).show();}
  });
  if(primary)homeSponsor=coffee;
 }
 void home(){
  if(overlay!=null)root.removeView(overlay);overlay=null;accessStatus=null;notifyStatus=null;soundStatus=null;vibrationStatus=null;step=-1;replay=false;
  for(int i=0;i<root.getChildCount();i++)root.getChildAt(i).setVisibility(View.VISIBLE);
  updateSearchControls();refresh();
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
   box=card(panel,"預覽訊息與開啟聊天室");
   note(box,(prefs.getBoolean(Listener.TAP_PREVIEW,false)?"短按首頁訊息查看預覽，長按開啟原聊天室。":"短按首頁訊息開啟原聊天室，長按查看預覽。")+"也可以展開手機通知後按「預覽」閱讀全文。");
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
  if(tour!=null){finishTour();return;}
  if(overlay==null){if(selecting)setSelecting(false);else if(searching)toggleSearch();else super.onBackPressed();return;}
  if(step>0)showGuide(step-1);else if(step==0)finishGuide();else home();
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
 String testVersion(){
  try{return Updates.installed(this);}catch(Exception ignored){return "";}
 }
 boolean demoBanner;
 void showUpdate(String tag){
  if(tag==null && demoBanner)return;
  renderUpdate(tag,false);
 }
 void renderUpdate(String tag,boolean demo){
  if(java.util.Objects.equals(tag,bannerTag) && demoBanner==demo)return;
  demoBanner=demo;bannerTag=tag;homeSponsor=null;updateSlot.removeAllViews();
  if(tag==null){sponsorButton(updateSlot,true);return;}
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
  row.setPadding(dp(10),dp(4),dp(4),dp(4));row.setBackground(shape(0xff20251b,LIME,12));updateSlot.addView(row);
  row.addView(text(demo?"更新提醒示範":"有新版本 "+tag,15,true),new LinearLayout.LayoutParams(0,-2,1));
  button(row,"更新",v->{if(demo)Updates.message(this,"這是測試示範");else Updates.install(this,tag);}).setTextColor(LIME);
  button(row,"稍候",v->{if(!demo)Updates.snooze(this);renderUpdate(null,false);armReminder();});
  note(updateSlot,UPDATE_NOTICE);
  LinearLayout details=new LinearLayout(this);details.setOrientation(1);details.setPadding(dp(12),0,dp(12),dp(8));
  details.setBackground(shape(0xff20251b,0,12));details.setVisibility(View.GONE);updateSlot.addView(details);
  TextView notes=text(demo?"• 改善連續收到 LINE 訊息時，第一則預覽偶爾重複出現的問題。\n• 首頁更新提醒可展開查看本次更新內容及完整版本歷程。\n• 調整免責聲明的下載來源提醒。":"正在讀取更新內容…",15,false);
  details.addView(notes);
  action(details,"查看完整更新歷程 ↗",false,v->launch(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/"+Updates.REPO+"/blob/main/README.md#版本更新歷程"))));
  Button expand=button(row,"⌄",v->{});expand.setContentDescription("展開更新內容");
  expand.setOnClickListener(v->{
   boolean open=details.getVisibility()!=View.VISIBLE;
   details.setVisibility(open?View.VISIBLE:View.GONE);expand.setText(open?"⌃":"⌄");
   expand.setContentDescription(open?"收合更新內容":"展開更新內容");
   if(open && !demo && notes.getTag()==null){
    notes.setTag(tag);Updates.loadNotes(this,tag,notes);
   }
  });
 }
 protected void onStart(){super.onStart();rotateSponsor();hintPlayed=false;visible=true;armReminder();Updates.foreground(this);}
 protected void onStop(){visible=false;list.removeCallbacks(introduceSwipe);stopHint();updateSlot.removeCallbacks(checkAfterDelay);super.onStop();}
 protected void onResume(){super.onResume();prefs.registerOnSharedPreferenceChangeListener(this);refresh();if(updateCardBody!=null)updateCardBody.run();}
 protected void onPause(){prefs.unregisterOnSharedPreferenceChangeListener(this);super.onPause();}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);refresh();}
 public void onSharedPreferenceChanged(SharedPreferences s,String k){if(k.startsWith("received") || k.startsWith("posted") || k.startsWith("confirmed") || k.equals("deliveryLog"))updatePermissions();if("historyRevision".equals(k)){refresh();if(updateCardBody!=null)updateCardBody.run();}}
 String lastEvent(String key){
  long at=prefs.getLong(key,0);
  return at==0?"尚無紀錄":new SimpleDateFormat("MM/dd HH:mm:ss",Locale.TAIWAN).format(new Date(at));
 }
 void updatePermissions(){
  if(accessStatus==null || notifyStatus==null)return;
  String log=prefs.getString("deliveryLog","");
  diagnostics.setText("監聽服務　"+(Listener.connected==null?"未連線":"已連線")
    +"\nLINE　最近收到 "+lastEvent("receivedLINE")+"\n最近請求發送 "+lastEvent("postedLINE")+"\n最近系統確認 "+lastEvent("confirmedLINE")
    +"\n\nLINE WORKS　最近收到 "+lastEvent("receivedLINE WORKS")+"\n最近請求發送 "+lastEvent("postedLINE WORKS")+"\n最近系統確認 "+lastEvent("confirmedLINE WORKS")
    +"\n\n最近事件　"+(log.isEmpty()?"尚無紀錄":log.split("\n",2)[0]));
  status(accessStatus,Listener.manager(this).isNotificationListenerAccessGranted(new ComponentName(this,Listener.class)));
  boolean enabled=Listener.ready(this);
  status(notifyStatus,enabled);
  NotificationChannel channel=Listener.manager(this).getNotificationChannel(Listener.CHANNEL);
  if(soundStatus!=null){
   boolean alerts=enabled && channel!=null && channel.getImportance()>=NotificationManager.IMPORTANCE_DEFAULT;
   settingStatus(soundStatus,"聲音",alerts && channel.getSound()!=null);
   settingStatus(vibrationStatus,"震動",alerts && channel.shouldVibrate());
  }
 }
 void settingStatus(TextView label,String name,boolean enabled){
  status(label,enabled);
  label.setText((enabled?"● ":"○ ")+name+(enabled?"已開啟":"未開啟"));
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
  SwipeRow touchedRow;
  boolean dismissing,refreshPending;
  boolean swiping;
  final int slop;
  HistoryList(){super(Home.this);slop=ViewConfiguration.get(Home.this).getScaledTouchSlop();}
  void ignoreSwipe(){touchedId=null;}
  @Override public boolean dispatchTouchEvent(MotionEvent event){
   if(dismissing)return true;
   int action=event.getActionMasked();
   float x=event.getX(),y=event.getY();
   if(action==MotionEvent.ACTION_DOWN){
    hintPlayed=true;stopHint();
    downX=x;downY=y;swiping=false;touchedId=null;
    int pos=pointToPosition((int)x,(int)y);
    View child=getChildAt(pos-getFirstVisiblePosition());
    touchedRow=child instanceof SwipeRow?(SwipeRow)child:null;
    if(!selecting && touchedRow!=null){
     touchedId=(Long)touchedRow.getTag();touchedRow.resetSlide();
    }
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
    SwipeRow row=touchedRow;
    float distance=Math.min(row.getWidth(),Math.max(0,left));
    if(action!=MotionEvent.ACTION_CANCEL)row.slideTo(distance);
    if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL){
     Long id=touchedId;swiping=false;touchedId=null;
     boolean commit=action==MotionEvent.ACTION_UP && id!=null && distance>row.getWidth()*0.5f && left>vertical*1.5f;
     if(commit){
      dismissing=true;
      row.settle(true,()->{
       dismissing=false;refreshPending=false;removeRecords(Collections.singleton(id));
      });
     }else{
      row.settle(false,null);
      if(refreshPending){refreshPending=false;refresh();}
     }
    }
    return true;
   }
   return super.dispatchTouchEvent(event);
  }
 }
 void refresh(){
  HistoryList historyList=(HistoryList)list;
  if(historyList.swiping || historyList.dismissing){historyList.refreshPending=true;return;}
  updatePermissions();
  entries.clear();String last="";String today=day.format(new Date());
  Set<Long> live=new HashSet<>();
  String query=searching?searchField.getText().toString().trim().toLowerCase(Locale.ROOT):"";
  for(String[] row:History.get(this).recent()){
   if(!query.isEmpty() && !row[0].toLowerCase(Locale.ROOT).contains(query)
       && !row[1].toLowerCase(Locale.ROOT).contains(query)
       && !row[5].toLowerCase(Locale.ROOT).contains(query))continue;
   if(selecting)live.add(Long.parseLong(row[3]));
   String date=day.format(new Date(Long.parseLong(row[2])));
   if(!last.equals(date)){entries.add(today.equals(date)?"今天":date);last=date;}
   entries.add(row);
  }
  if(selecting){selected.retainAll(live);updateSelection();}
  if(entries.isEmpty())entries.add(!query.isEmpty()?"找不到符合的通知，試試其他關鍵字。":"尚無訊息。請在右上角設定開啟通知權限。");
  if(feed==null){feed=new Feed();list.setAdapter(feed);}else feed.notifyDataSetChanged();
  list.removeCallbacks(introduceSwipe);list.postDelayed(introduceSwipe,300);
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
   MessageDisplay display=new MessageDisplay(row[0],row[1],row[4],row[5]);
   String source=display.source;
   boolean works=source.equals("LINE WORKS");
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
   TextView roomName=text(display.room,12,false);roomName.setTextColor(0xffbfc2c6);
   roomName.setSingleLine(true);roomName.setEllipsize(android.text.TextUtils.TruncateAt.END);
   roomName.setPadding(dp(6),0,dp(6),0);
   top.addView(roomName,new LinearLayout.LayoutParams(0,-2,1));
   TextView time=text(clock.format(new Date(Long.parseLong(row[2]))),13,false);time.setTextColor(0xffc2c3c7);top.addView(time);
   TextView title=text(display.speaker,19,true);title.setPadding(0,dp(4),0,0);main.addView(title);
   TextView body=new HistoryBody(Home.this,display.body);
   body.setEllipsize(android.text.TextUtils.TruncateAt.END);
   body.setTextColor(0xffdedee0);
   main.addView(body);
   TextView arrow=text("›",21,false);arrow.setTextColor(0xffaaacaf);line.addView(arrow);
   View divider=new View(Home.this);divider.setBackgroundColor(0xff303033);outer.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));return new SwipeRow(outer,id);
  }
 }
}
