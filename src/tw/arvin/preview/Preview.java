package tw.arvin.preview;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public class Preview extends Activity {
 static Intent intent(Context c,long id){return new Intent(c,Preview.class).putExtra("id",id);}
 public void onCreate(Bundle state){
  super.onCreate(state);
  long id=getIntent().getLongExtra("id",-1);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff101216);
  int padding=Math.round(20*getResources().getDisplayMetrics().density);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(padding+i.getSystemWindowInsetLeft(),padding+i.getSystemWindowInsetTop(),padding+i.getSystemWindowInsetRight(),padding+i.getSystemWindowInsetBottom());return i;});setContentView(root);
  TextView heading=new TextView(this);heading.setText("訊息預覽");heading.setTextSize(24);root.addView(heading);
  LinearLayout actions=new LinearLayout(this);root.addView(actions);
  Button back=new Button(this);back.setText("返回通知紀錄");
  back.setOnClickListener(v->{
   Intent history=new Intent(this,Home.class).setAction(Home.SHOW_HISTORY);
   history.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
   startActivity(history);finish();
  });
  actions.addView(back,new LinearLayout.LayoutParams(0,-2,1));
  Button chat=new Button(this);chat.setText("跳至對話");chat.setEnabled(false);
  actions.addView(chat,new LinearLayout.LayoutParams(0,-2,1));
  ScrollView scroll=new ScrollView(this);root.addView(scroll);LinearLayout content=new LinearLayout(this);content.setOrientation(1);scroll.addView(content);
  try(Cursor row=History.get(this).getReadableDatabase().rawQuery("SELECT title,body,token,roomName FROM items WHERE id=?",new String[]{Long.toString(id)})){
   if(!row.moveToFirst()){line(content,"這則預覽已清除或超過保存上限。",17,0xffeeeeee);return;}
   LinearLayout identity=new LinearLayout(this);identity.setGravity(Gravity.CENTER_VERTICAL);content.addView(identity);
   String label=Avatar.show(this,identity,id,row.getString(0),row.getString(2));
   String title=row.getString(0);
   MessageDisplay display=new MessageDisplay(title,row.getString(1),row.getString(2),row.getString(3));
   String category=label.isEmpty()?display.source:display.source+" · "+label;
   String header=display.room.isEmpty()?category:category+"　"+display.room;
   line(identity,"  "+header,15,0xffdedee0);
   line(content,display.speaker,20,display.source.equals("LINE WORKS")?0xff80b7ff:0xffb4f44c);
   chat.setEnabled(true);chat.setOnClickListener(v->Chat.open(this,id,title));
   line(content,display.body,18,0xffeeeeee).setTextIsSelectable(true);

  }
 }
 TextView line(LinearLayout parent,String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);int pad=Math.round(12*getResources().getDisplayMetrics().density);t.setPadding(0,pad,0,pad);parent.addView(t);return t;}
}
