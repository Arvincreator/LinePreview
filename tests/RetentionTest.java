package tw.arvin.preview;
import java.util.*;
class RetentionTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(Retention.DEFAULT==40 && !Retention.valid(0) && !Retention.valid(41) && Retention.normalize(300)==40 && Retention.normalize(12)==12);
  int cases=0;
  List<Integer> full=new ArrayList<>();
  for(int i=1;i<=300;i++)full.add(i);
  List<Integer> active=new ArrayList<>();
  for(int i=1;i<=300;i++){
   active.add(i);
   active.removeAll(Retention.expired(active,40,null));
   check(active.equals(full.subList(Math.max(0,i-40),i)));cases++;
  }
  for(int limit=1;limit<=40;limit++){
   check(Retention.valid(limit));
   ArrayList<Integer> shuffled=new ArrayList<>(full);
   Collections.shuffle(shuffled,new Random(limit));
   check(Retention.expired(shuffled,limit,null).equals(full.subList(0,300-limit)));
   check(Retention.expired(shuffled,limit,301).equals(full.subList(0,301-limit)));
   check(Retention.expired(shuffled,limit,12).equals(full.subList(0,300-limit)));
   check(shuffled.size()==300);cases+=3;
  }
  check(Retention.expired(Arrays.asList(8,7,9),3,1).isEmpty());
  check(Retention.expired(Collections.emptyList(),40,null).isEmpty());
  System.out.println(cases+" retention checks plus boundary cases passed");
 }
}
