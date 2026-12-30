package tw.arvin.preview;
import java.util.*;

final class Retention {
 static final String KEY="previewLimit";
 static final int DEFAULT=40, MAX=40;
 static int normalize(int n){return valid(n)?n:DEFAULT;}
 static boolean valid(int n){return n>=1 && n<=MAX;}
 // The notification ID is the AUTOINCREMENT history ID. Edits to older
 // previews must not promote them ahead of newly received messages.
 static List<Integer> expired(Collection<Integer> active,int limit,Integer incoming){
  if(!valid(limit))throw new IllegalArgumentException();
  TreeSet<Integer> ordered=new TreeSet<>(active);
  boolean reserved=incoming!=null && ordered.add(incoming);
  List<Integer> result=new ArrayList<>();
  while(ordered.size()>limit){
   Integer id=ordered.pollFirst();
   if(!reserved || !id.equals(incoming))result.add(id);
  }
  return result;
 }
}
