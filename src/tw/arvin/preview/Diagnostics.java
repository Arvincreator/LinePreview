package tw.arvin.preview;

import android.content.*;
import java.text.SimpleDateFormat;
import java.util.*;

final class Diagnostics {
 static synchronized void log(Context context,String source,String event){
  SharedPreferences prefs=context.getSharedPreferences("ui",0);
  String line=new SimpleDateFormat("MM/dd HH:mm:ss",Locale.TAIWAN).format(new Date())+" "+source+" "+event+"\n";
  String all=line+prefs.getString("deliveryLog","");
  int end=0;
  for(int i=0;i<120;i++){
   end=all.indexOf('\n',end)+1;
   if(end==0)break;
  }
  prefs.edit().putString("deliveryLog",end==0?all:all.substring(0,end)).apply();
 }
}
