package tw.arvin.preview;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.util.*;
class History extends SQLiteOpenHelper {
 static History db;
 static synchronized History get(Context c){if(db==null) db=new History(c.getApplicationContext());return db;}
 private History(Context c){super(c,"preview.db",null,2);}
 public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE items(id INTEGER PRIMARY KEY AUTOINCREMENT, token TEXT UNIQUE, title TEXT, body TEXT, stamp INTEGER)");}
 public void onUpgrade(SQLiteDatabase d,int a,int b){if(a<2)d.execSQL("UPDATE items SET title='【LINE】' || title");}
 long add(String token,String title,String body,long stamp){
  ContentValues v=new ContentValues();v.put("token",token);v.put("title",title);v.put("body",body);v.put("stamp",stamp);
  SQLiteDatabase d=getWritableDatabase();long id=d.insertWithOnConflict("items",null,v,SQLiteDatabase.CONFLICT_IGNORE);
  if(id!=-1)d.execSQL("DELETE FROM items WHERE id <= (SELECT id FROM items ORDER BY id DESC LIMIT 1 OFFSET 300)");
  return id;
 }
 ArrayList<String[]> recent(){ArrayList<String[]> rows=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT title,body,stamp,id FROM items ORDER BY stamp DESC,id DESC",null)){while(c.moveToNext())rows.add(new String[]{c.getString(0),c.getString(1),c.getString(2),c.getString(3)});}return rows;}
 void clear(){getWritableDatabase().delete("items",null,null);}
}
