package tw.arvin.preview;
import java.util.*;

final class Recovery {
 static final long COOLDOWN=600000L;
 static final String LAST="lastTrayRecovery";
 static boolean eligible(boolean connected,boolean enabled,boolean retained,boolean seen,boolean active,boolean same){
  return connected && enabled && retained && !seen && !active && same;
 }
 static List<Integer> oldest(Set<Integer> active,int incoming,int limit,long now,long last){
  if(limit<30 || active.size()<30 || active.size()>limit || active.contains(incoming)
     || (last>0 && now-last<COOLDOWN))return Collections.emptyList();
  List<Integer> selected=new ArrayList<>();
  for(int id:new TreeSet<>(active)){
   if(id>=incoming)break;
   selected.add(id);
   if(selected.size()==5)return selected;
  }
  return Collections.emptyList();
 }
}
