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
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);root.addView(top);
  TextView heading=new TextView(this);heading.setText("訊息預覽");heading.setTextSize(24);top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
  Button close=new Button(this);close.setText("關閉");close.setOnClickListener(v->finish());top.addView(close);
  ScrollView scroll=new ScrollView(this);root.addView(scroll);LinearLayout content=new LinearLayout(this);content.setOrientation(1);scroll.addView(content);
  try(Cursor row=History.get(this).getReadableDatabase().rawQuery("SELECT title,body,token FROM items WHERE id=?",new String[]{Long.toString(id)})){
   if(!row.moveToFirst()){line(content,"這則預覽已清除或超過保存上限。",17,0xffeeeeee);return;}
   LinearLayout identity=new LinearLayout(this);identity.setGravity(Gravity.CENTER_VERTICAL);content.addView(identity);
   String label=Avatar.show(this,identity,id,row.getString(0),row.getString(2));
   if(!label.isEmpty())line(identity,"  "+label,15,0xffdedee0);
   String title=row.getString(0);line(content,title,20,title.startsWith("【LINE WORKS】")?0xff80b7ff:0xffb4f44c);
   line(content,row.getString(1),18,0xffeeeeee).setTextIsSelectable(true);

  }
 }
 TextView line(LinearLayout parent,String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);int pad=Math.round(12*getResources().getDisplayMetrics().density);t.setPadding(0,pad,0,pad);parent.addView(t);return t;}
}
