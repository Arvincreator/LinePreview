package tw.arvin.preview;

import android.content.Context;
import android.icu.text.BreakIterator;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.widget.TextView;

final class HistoryBody extends TextView {
 private static final int LIMIT = 10;
 private static final String NOTE = "（完整內容請另進全文預覽或原對話）";
 private final String message;
 private int fittedWidth = -1;

 HistoryBody(Context context, String message) {
  super(context);
  this.message = message;
  setTextSize(16);
  setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
  setMaxLines(LIMIT);
  setText(message);
 }

 private StaticLayout layoutFor(CharSequence text, int width) {
  return StaticLayout.Builder.obtain(text, 0, text.length(), getPaint(), width)
    .setMaxLines(LIMIT + 1).setBreakStrategy(getBreakStrategy())
    .build();
 }

 private CharSequence excerpt(int end) {
  SpannableStringBuilder text = new SpannableStringBuilder(message, 0, end);
  text.append('…');
  int start = text.length();
  text.append(NOTE);
  text.setSpan(new RelativeSizeSpan(0.75f), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  text.setSpan(new ForegroundColorSpan(0xffbfc2c6), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  return text;
 }

 @Override protected void onMeasure(int widthSpec, int heightSpec) {
  int width = MeasureSpec.getSize(widthSpec) - getCompoundPaddingLeft() - getCompoundPaddingRight();
  if (width > 0 && width != fittedWidth && MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED) {
   fittedWidth = width;
   StaticLayout full = layoutFor(message, width);
   if (full.getLineCount() <= LIMIT) {
    setText(message);
   } else {
    // Reserve space for the hint within the same ten lines.
    int low = 0, high = full.getLineEnd(LIMIT - 1);
    while (low < high) {
     int mid = low + (high - low + 1) / 2;
     if (layoutFor(excerpt(mid), width).getLineCount() <= LIMIT) low = mid;
     else high = mid - 1;
    }
    BreakIterator letters = BreakIterator.getCharacterInstance();
    letters.setText(message);
    int end = letters.isBoundary(low) ? low : letters.preceding(low);
    while (end > 0 && Character.isWhitespace(message.charAt(end - 1))) end--;
    setText(excerpt(end));
   }
  }
  super.onMeasure(widthSpec, heightSpec);
 }
}
