package tw.arvin.preview;
import java.util.*;
class RecoveryTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  for(int flags=0;flags<64;flags++)
   check(Recovery.eligible((flags&1)!=0,(flags&2)!=0,(flags&4)!=0,(flags&8)!=0,(flags&16)!=0,(flags&32)!=0)==(flags==39));
  Set<Integer> ids=new HashSet<>();
  for(int count=0;count<=40;count++){
   if(count>0)ids.add(count);
   for(int limit=1;limit<=40;limit++){
    List<Integer> result=Recovery.oldest(ids,41,limit,1000000,0);
    check(result.equals(count>=30 && count<=limit?Arrays.asList(1,2,3,4,5):Collections.emptyList()));
    check(ids.size()==count);
   }
  }
  check(Recovery.oldest(ids,41,40,1000000,400001).isEmpty());
  check(Recovery.oldest(ids,41,40,1000000,400000).size()==5);
  check(Recovery.oldest(ids,35,40,1000000,0).isEmpty());
  ids.remove(4);
  check(Recovery.oldest(ids,4,40,1000000,0).isEmpty());
  check(Recovery.oldest(ids,41,40,1000000,0).equals(Arrays.asList(1,2,3,5,6)));
  System.out.println("Recovery guards, 1640 count/limit cases and cooldown passed");
 }
}
