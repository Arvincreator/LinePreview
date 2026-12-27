package tw.arvin.preview;
import static tw.arvin.preview.DeliveryPolicy.Step.*;
class PolicyTest{
 public static void main(String[] args){
  int n=0;
  for(int i=0;i<64;i++){
   boolean active=(i&1)!=0,removed=(i&2)!=0,seen=(i&4)!=0,second=(i&8)!=0,retry=(i&16)!=0,same=(i&32)!=0;
   DeliveryPolicy.Step step=DeliveryPolicy.decide(active,removed,seen,second,retry,same);
   if((step==CONFIRM)!=(active&&!removed))throw new AssertionError(i);
   if((step==RETRY)!=(!active&&!removed&&!seen&&second&&!retry&&same))throw new AssertionError(i);
   if((step==WAIT)!=(!active&&!removed&&!second))throw new AssertionError(i);
   n++;
  }
  System.out.println(n+" policy cases passed");
 }
}
