package tw.arvin.preview;

final class DeliveryPolicy {
 enum Step { CONFIRM, WAIT, RETRY, KEEP }
 static Step decide(boolean active,boolean removed,boolean observed,boolean secondCheck,boolean retried,boolean sameOriginal){
  if(removed)return Step.KEEP;
  if(active)return Step.CONFIRM;
  if(!secondCheck)return Step.WAIT;
  if(observed || retried || !sameOriginal)return Step.KEEP;
  return Step.RETRY;
 }
}
