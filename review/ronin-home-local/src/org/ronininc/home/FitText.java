package org.ronininc.home;
import android.content.Context;
import android.graphics.Paint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;
/** One line of text that gets smaller where the text set in Android is too wide or too high for its place. Dots only when even the smallest does not fit. */
public final class FitText extends TextView {
 private final float size,least;private int fitted,fittedHeight;
 public FitText(Context c,String s,float sp,float leastDp){
  super(c);setText(s);setTextSize(sp);size=getTextSize();least=leastDp*getResources().getDisplayMetrics().density;setMaxLines(1);setEllipsize(TextUtils.TruncateAt.END);
 }
 @Override protected void onTextChanged(CharSequence s,int from,int before,int after){super.onTextChanged(s,from,before,after);fitted=0;requestLayout();}
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  int room=View.MeasureSpec.getMode(widthSpec)==View.MeasureSpec.UNSPECIFIED?0:View.MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight();
  int height=View.MeasureSpec.getMode(heightSpec)==View.MeasureSpec.EXACTLY?View.MeasureSpec.getSize(heightSpec)-getPaddingTop()-getPaddingBottom():0;
  if(room>0&&(room!=fitted||height!=fittedHeight)){
   fitted=room;fittedHeight=height;setTextSize(TypedValue.COMPLEX_UNIT_PX,size);float most=size;
   if(height>0){Paint.FontMetricsInt line=getPaint().getFontMetricsInt();most=Math.max(least,Math.min(size,size*height/(line.bottom-line.top+1)));setTextSize(TypedValue.COMPLEX_UNIT_PX,most);}
   String s=getText().toString();setTextSize(TypedValue.COMPLEX_UNIT_PX,GridFit.name(most,getPaint().measureText(s),room-1,least));
   // Letters are not exactly half as wide at half the size: take the last bit off by measuring again.
   for(int i=0;i<20&&getTextSize()>least&&getPaint().measureText(s)>room-1;i++)setTextSize(TypedValue.COMPLEX_UNIT_PX,Math.max(least,getTextSize()*.98f));
  }
  super.onMeasure(widthSpec,heightSpec);
 }
}
