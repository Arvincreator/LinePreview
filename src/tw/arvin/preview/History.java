package tw.arvin.preview;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.util.*;
class History extends SQLiteOpenHelper {
 static History db;
 static synchronized History get(Context c){if(db==null) db=new History(c.getApplicationContext());return db;}
 private History(Context c){super(c,"preview.db",null,14);}
 public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE items(id INTEGER PRIMARY KEY AUTOINCREMENT, token TEXT UNIQUE, title TEXT, body TEXT, stamp INTEGER, roomName TEXT NOT NULL DEFAULT '', formats INTEGER NOT NULL DEFAULT 0)");createNative(d);createAttachments(d);createAvatars(d);createAliases(d);createRoutes(d);}
 private void createNative(SQLiteDatabase d){
  d.execSQL("CREATE TABLE IF NOT EXISTS native_messages(item INTEGER PRIMARY KEY, nativeId TEXT UNIQUE, square INTEGER NOT NULL DEFAULT -1)");
  d.execSQL("CREATE TRIGGER IF NOT EXISTS clear_native AFTER DELETE ON items BEGIN DELETE FROM native_messages WHERE item=OLD.id; END");
 }
 long idForNative(String nativeId){
  try(Cursor c=getReadableDatabase().rawQuery("SELECT item FROM native_messages WHERE nativeId=?",new String[]{nativeId})){
   return c.moveToFirst()?c.getLong(0):-1;
  }
 }
 int squareFlag(long id){
  try(Cursor c=getReadableDatabase().rawQuery("SELECT square FROM native_messages WHERE item=?",new String[]{Long.toString(id)})){
   return c.moveToFirst()?c.getInt(0):-1;
  }
 }
 private void createAttachments(SQLiteDatabase d){
  d.execSQL("CREATE TABLE IF NOT EXISTS attachments(id INTEGER PRIMARY KEY,image BLOB NOT NULL)");
  d.execSQL("CREATE TRIGGER IF NOT EXISTS clear_attachment AFTER DELETE ON items BEGIN DELETE FROM attachments WHERE id=OLD.id; END");
 }
 private void createRoutes(SQLiteDatabase d){
  d.execSQL("CREATE TABLE IF NOT EXISTS routes(id INTEGER PRIMARY KEY, route TEXT NOT NULL)");
  d.execSQL("CREATE TRIGGER IF NOT EXISTS clear_route AFTER DELETE ON items BEGIN DELETE FROM routes WHERE id=OLD.id; END");
 }
 long idForToken(String token){
  try(Cursor c=getReadableDatabase().rawQuery("SELECT id FROM items WHERE token=? UNION ALL SELECT item FROM aliases WHERE token=? LIMIT 1",new String[]{token,token})){
   return c.moveToFirst()?c.getLong(0):-1;
  }
 }
 void rememberRoute(long id,String route){
  getWritableDatabase().execSQL("INSERT OR REPLACE INTO routes(id,route) SELECT id,? FROM items WHERE id=?",new Object[]{route,id});
 }
 String routeFor(long id){
  try(Cursor c=getReadableDatabase().rawQuery("SELECT route FROM routes WHERE id=?",new String[]{Long.toString(id)})){
   return c.moveToFirst()?c.getString(0):null;
  }
 }
 List<Long> sameConversation(long id){
  List<Long> ids=new ArrayList<>();ids.add(id);
  try(Cursor c=getReadableDatabase().rawQuery("SELECT id FROM routes WHERE route=(SELECT route FROM routes WHERE id=?) AND id<>? ORDER BY id DESC",new String[]{Long.toString(id),Long.toString(id)})){
   while(c.moveToNext())ids.add(c.getLong(0));
  }
  return ids;
 }
 private void createAliases(SQLiteDatabase d){
  d.execSQL("CREATE TABLE IF NOT EXISTS aliases(token TEXT PRIMARY KEY,item INTEGER NOT NULL)");
  d.execSQL("CREATE TRIGGER IF NOT EXISTS clear_alias AFTER DELETE ON items BEGIN DELETE FROM aliases WHERE item=OLD.id; END");
 }
 private void createAvatars(SQLiteDatabase d){
  d.execSQL("CREATE TABLE IF NOT EXISTS avatars(id INTEGER PRIMARY KEY,label TEXT NOT NULL,image BLOB NOT NULL)");
  d.execSQL("CREATE TRIGGER IF NOT EXISTS clear_avatar AFTER DELETE ON items BEGIN DELETE FROM avatars WHERE id=OLD.id; END");
 }
 public void onUpgrade(SQLiteDatabase d,int oldVersion,int newVersion){
  if(oldVersion<2)d.execSQL("UPDATE items SET title='【LINE】' || title");
  if(oldVersion>=3 && oldVersion<=5){
   d.execSQL("ALTER TABLE items RENAME TO items_test");
   onCreate(d);
   d.execSQL("INSERT INTO items(id,token,title,body,stamp) SELECT id,token,title,body,stamp FROM items_test");
   d.execSQL("UPDATE sqlite_sequence SET seq=MAX(seq,COALESCE((SELECT seq FROM sqlite_sequence WHERE name='items_test'),0)) WHERE name='items'");
   d.execSQL("DROP TABLE items_test");
  }else if(oldVersion<10){
   d.execSQL("ALTER TABLE items ADD COLUMN roomName TEXT NOT NULL DEFAULT ''");
  }
  if(oldVersion<11 && (oldVersion<3 || oldVersion>5))d.execSQL("ALTER TABLE items ADD COLUMN formats INTEGER NOT NULL DEFAULT 0");
  if(oldVersion==12){
   d.execSQL("DROP TRIGGER IF EXISTS clear_lengths");
   d.execSQL("DROP TABLE IF EXISTS lengths");
  }
  createNative(d);createAttachments(d);createAvatars(d);createAliases(d);createRoutes(d);
 }
 // A LINE post can first contain a clipped message and then its full text.
 private boolean sameRevision(String oldToken,String newToken,long oldTime,long newTime,boolean alternateFormat){
  try{
   int a=oldToken.lastIndexOf("]#"), b=newToken.lastIndexOf("]#");
   if(a<0 || b<0 || !oldToken.substring(a+1).equals(newToken.substring(b+1)))return false;
   org.json.JSONArray old=new org.json.JSONArray(oldToken.substring(0,a+1));
   org.json.JSONArray next=new org.json.JSONArray(newToken.substring(0,b+1));
   if(!old.getString(1).equals(next.getString(1)) || !old.getString(2).equals(next.getString(2)))return false;
   boolean samePost=old.getString(0).equals(next.getString(0));
   String first=old.getString(3),second=next.getString(3);
   return MessageRevision.matches(first,second,next.getString(2),samePost,oldTime,newTime,
      old.getString(1).equals(old.getString(2)),alternateFormat);
  }catch(org.json.JSONException ignored){return false;}
 }
 // Match earlier entries in a cumulative notification one-to-one. Its last
 // entry is new unless its exact token has already been recorded.
 long add(String token,String title,String body,long stamp,String roomName,boolean earlier,Set<Long> used,int format,List<Long> evicted,String nativeId,int square,boolean restoreOnly){
  SQLiteDatabase d=getWritableDatabase();
  d.beginTransaction();
  try{
   long id=nativeId==null?-1:idForNative(nativeId);
   if(restoreOnly && id<0)return -1;
   boolean expanded=false;
   if(id>=0){
    String[] saved=item(id);
    MessageDisplay previous=new MessageDisplay(saved[0],saved[1],saved[4],saved[5]);
    MessageDisplay incoming=new MessageDisplay(title,body,token,roomName);
    if(incoming.body.codePointCount(0,incoming.body.length())>previous.body.codePointCount(0,previous.body.length())){
     d.execSQL("INSERT OR IGNORE INTO aliases(token,item) VALUES(?,?)",new Object[]{saved[4],id});
     d.execSQL("UPDATE items SET token=?,title=?,body=?,roomName=CASE WHEN ?='' THEN roomName ELSE ? END WHERE id=?",new Object[]{token,title,body,roomName,roomName,id});
     expanded=true;
    }
   }else id=idForToken(token);
   // Only an unbound legacy row can acquire a previously unseen native ID.
   String eligible=nativeId==null?"":" AND NOT EXISTS(SELECT 1 FROM native_messages m WHERE m.item=items.id AND m.nativeId IS NOT NULL)";
   if(id<0){
    String[] args={title,Long.toString(stamp-120000),Long.toString(stamp+120000)};
    try(Cursor c=d.rawQuery("SELECT id,token,body,stamp,roomName,formats FROM items WHERE title=? AND stamp BETWEEN ? AND ?"+eligible+" ORDER BY id DESC",args)){
     while(c.moveToNext()){
      long candidate=c.getLong(0);
      if(used.contains(candidate) || (!roomName.isEmpty() && !c.getString(4).isEmpty() && !roomName.equals(c.getString(4))))continue;
      if(!sameRevision(c.getString(1),token,c.getLong(3),stamp,c.getInt(5)!=0 && (c.getInt(5)&format)==0))continue;
      id=candidate;
      d.execSQL("INSERT INTO aliases(token,item) VALUES(?,?)",new Object[]{token,id});
      if(body.length()>c.getString(2).length()){
       d.execSQL("UPDATE items SET token=?,body=? WHERE id=?",new Object[]{token,body,id});
       d.execSQL("INSERT OR IGNORE INTO aliases(token,item) VALUES(?,?)",new Object[]{c.getString(1),id});
       expanded=true;
      }
      break;
     }
    }
   }
   if(id<0 && earlier){
    String[] args={title,body,Long.toString(stamp-5000),Long.toString(stamp+5000),Long.toString(stamp)};
    try(Cursor c=d.rawQuery("SELECT id FROM items WHERE title=? AND body=? AND stamp BETWEEN ? AND ?"+eligible+" ORDER BY ABS(stamp-?),id",args)){
     while(c.moveToNext()){
      long candidate=c.getLong(0);
      if(!used.contains(candidate)){
       id=candidate;
       d.execSQL("INSERT INTO aliases(token,item) VALUES(?,?)",new Object[]{token,id});
       break;
      }
     }
    }
   }
   boolean fresh=id<0;
   if(fresh){
    ContentValues v=new ContentValues();v.put("token",token);v.put("title",title);v.put("body",body);v.put("stamp",stamp);v.put("roomName",roomName);
    v.put("formats",format);
    id=d.insertOrThrow("items",null,v);
    try(Cursor expired=d.rawQuery("SELECT id FROM items ORDER BY id DESC LIMIT -1 OFFSET 300",null)){
     while(expired.moveToNext())evicted.add(expired.getLong(0));
    }
    for(long expired:evicted)d.delete("items","id=?",new String[]{Long.toString(expired)});
   }
   if(!fresh)d.execSQL("UPDATE items SET formats=formats | ? WHERE id=?",new Object[]{format,id});
   if(nativeId!=null || square>=0){
    d.execSQL("INSERT OR IGNORE INTO native_messages(item) VALUES(?)",new Object[]{id});
    d.execSQL("UPDATE native_messages SET nativeId=COALESCE(nativeId,?),square=CASE WHEN ?<0 THEN square ELSE ? END WHERE item=?",new Object[]{nativeId,square,square,id});
   }
   used.add(id);
   d.setTransactionSuccessful();
   return fresh||expanded?id:-1;
  }finally{d.endTransaction();}
 }
 void fillRoomName(long id,String roomName){
  ContentValues values=new ContentValues();values.put("roomName",roomName);
  getWritableDatabase().update("items",values,"id=? AND roomName=''",new String[]{Long.toString(id)});
 }
 String[] item(long id){
  try(Cursor c=getReadableDatabase().rawQuery("SELECT title,body,stamp,id,token,roomName FROM items WHERE id=?",new String[]{Long.toString(id)})){
   if(!c.moveToFirst())return null;
   return new String[]{c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5)};
  }
 }
 ArrayList<String[]> recent(){ArrayList<String[]> rows=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT title,body,stamp,id,token,roomName FROM items ORDER BY stamp DESC,id DESC",null)){while(c.moveToNext())rows.add(new String[]{c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5)});}return rows;}
 void remove(Set<Long> ids){
  SQLiteDatabase d=getWritableDatabase();
  d.beginTransaction();
  try{
   for(long id:ids)d.delete("items","id=?",new String[]{Long.toString(id)});
   d.setTransactionSuccessful();
  }finally{d.endTransaction();}
 }
 void clear(){getWritableDatabase().delete("items",null,null);}
}
