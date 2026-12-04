package tw.arvin.preview;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
public class ApkFile extends ContentProvider {
 public boolean onCreate(){return true;}
 private File file(Uri uri){
  String s=uri.getLastPathSegment();if(s==null||!s.matches("LinePreview-[0-9]+\\.[0-9]+\\.[0-9]+\\.apk")||uri.getPathSegments().size()!=1)throw new IllegalArgumentException();
  return new File(getContext().getCacheDir(),s);
 }
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if(!"r".equals(mode))throw new SecurityException();return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);}
 public String getType(Uri u){return "application/vnd.android.package-archive";}
 public Cursor query(Uri u,String[] p,String s,String[] args,String sort){File f=file(u);if(p==null)p=new String[]{"_display_name","_size"};MatrixCursor c=new MatrixCursor(p);MatrixCursor.RowBuilder row=c.newRow();for(String col:p)row.add("_display_name".equals(col)?f.getName():"_size".equals(col)?f.length():null);return c;}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
