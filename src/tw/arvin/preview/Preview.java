package tw.arvin.preview;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

// Keep this entry point for pending intents from previous installations.
public class Preview extends Activity {
 static Intent intent(Context context,long id){
  return new Intent(context,Home.class).setAction(Home.SHOW_PREVIEW)
    .putExtra("id",id).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
 }
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  startActivity(intent(this,getIntent().getLongExtra("id",-1)));
  finish();
 }
}
