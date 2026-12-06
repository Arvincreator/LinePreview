package tw.arvin.preview;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class HistoryPreview {
 static void show(Home home, String[] row, long id) {
  MessageDisplay message = new MessageDisplay(row[0], row[1], row[4], row[5]);
  int tint = message.source.equals("LINE WORKS") ? 0xff80b7ff : 0xffb4f44c;
  Dialog dialog = new Dialog(home);
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  dialog.setTitle("全文預覽");
  LinearLayout card = new LinearLayout(home) {
   @Override protected void onMeasure(int widthSpec, int heightSpec) {
    int limit = Math.min(MeasureSpec.getSize(heightSpec), (int)(home.root.getHeight() * 0.84f));
    super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
   }
  };
  card.setOrientation(LinearLayout.VERTICAL);
  card.setPadding(home.dp(20), home.dp(20), home.dp(20), home.dp(16));
  card.setBackground(home.shape(0xff1c1d20, 0xff424449, 24));

  ScrollView scroll = new ScrollView(home);
  card.addView(scroll, new LinearLayout.LayoutParams(-1, -2, 1));
  LinearLayout content = new LinearLayout(home);
  content.setOrientation(LinearLayout.VERTICAL);
  scroll.addView(content);
  LinearLayout identity = new LinearLayout(home);
  identity.setGravity(Gravity.CENTER_VERTICAL);
  content.addView(identity);
  String label = Avatar.show(home, identity, id, row[0], row[4]);
  LinearLayout names = new LinearLayout(home);
  names.setOrientation(LinearLayout.VERTICAL);
  if(identity.getChildCount() > 0) names.setPadding(home.dp(12), 0, 0, 0);
  identity.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
  TextView source = home.text(label.isEmpty() ? message.source : message.source + " · " + label, 13, true);
  source.setTextColor(tint);
  names.addView(source);
  if(!message.room.isEmpty()) names.addView(home.text(message.room, 15, false));
  TextView speaker = home.text(message.speaker, 22, true);
  speaker.setPadding(0, home.dp(18), 0, home.dp(8));
  content.addView(speaker);
  TextView body = home.text(message.body, 17, false);
  body.setTextIsSelectable(true);
  body.setLineSpacing(home.dp(3), 1);
  content.addView(body);
  android.widget.ImageView thumbnail=new android.widget.ImageView(home);
  thumbnail.setContentDescription("訊息附件縮圖");
  thumbnail.setAdjustViewBounds(true);
  thumbnail.setMaxHeight(home.dp(260));
  thumbnail.setVisibility(View.GONE);
  content.addView(thumbnail,new LinearLayout.LayoutParams(-1,-2));

  TextView partialNotice = home.text("這則通知可能只顯示部分內容，請點『跳至對話』查看全文", 13, false);
  partialNotice.setTextColor(0xffb8bac0);
  partialNotice.setPadding(0, home.dp(8), 0, 0);
  content.addView(partialNotice);

  LinearLayout actions = new LinearLayout(home);
  actions.setPadding(0, home.dp(16), 0, 0);
  card.addView(actions);
  Button back = action(home, "返回通知紀錄", 0xff323439, Color.WHITE);
  actions.addView(back, new LinearLayout.LayoutParams(0, -2, 1));
  back.setOnClickListener(v -> dialog.dismiss());
  Button chat = action(home, "跳至對話", tint, 0xff131610);
  LinearLayout.LayoutParams buttonSize = new LinearLayout.LayoutParams(0, -2, 1);
  buttonSize.setMarginStart(home.dp(8));
  actions.addView(chat, buttonSize);
  chat.setOnClickListener(v -> Chat.open(home, id, row[0]));

  dialog.setContentView(card);
  Window window = dialog.getWindow();
  window.setBackgroundDrawableResource(android.R.color.transparent);
  window.setDimAmount(0.60f);
  window.setLayout(Math.min(home.dp(480), home.root.getWidth() - home.dp(32)), -2);
  dialog.setCanceledOnTouchOutside(true);
  if(home.messageCard!=null)home.messageCard.dismiss();
  home.messageCard=dialog;home.previewId=id;
  home.updateCardBody=()->{
   String[] latest=History.get(home).item(id);
   if(latest==null){dialog.dismiss();return;}
   if(thumbnail.getDrawable()==null){
    android.graphics.Bitmap image=Attachment.load(home,id);
    if(image!=null){thumbnail.setImageBitmap(image);thumbnail.setVisibility(View.VISIBLE);}
   }
   String value=new MessageDisplay(latest[0],latest[1],latest[4],latest[5]).body;
   boolean possiblyPartial = "社群".equals(label) && value.codePointCount(0, value.length()) == 50;
   partialNotice.setVisibility(possiblyPartial ? View.VISIBLE : View.GONE);
   if(!value.contentEquals(body.getText()))body.setText(value);
  };
  home.updateCardBody.run();
  dialog.setOnDismissListener(d->{if(home.messageCard==dialog){home.messageCard=null;home.previewId=-1;home.updateCardBody=null;}});
  dialog.show();
 }

 private static Button action(Home home, String label, int color, int ink) {
  Button button = new Button(home);
  button.setText(label);
  button.setTextColor(ink);
  button.setTextSize(15);
  button.setMinHeight(home.dp(48));
  button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33888888), home.shape(color, 0, 14), null));
  return button;
 }
}
