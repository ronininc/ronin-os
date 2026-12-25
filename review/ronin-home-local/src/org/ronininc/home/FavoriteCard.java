package org.ronininc.home;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
/** A favorite: the icon above its name. On a low screen beside it, so the icon does not shrink to a dot. */
final class FavoriteCard extends LinearLayout {
 private int shape=-1;
 FavoriteCard(Context c){super(c);}
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override protected void onMeasure(int w,int h){
  int wide=View.MeasureSpec.getSize(w),tall=View.MeasureSpec.getSize(h);
  boolean low=tall>0&&tall<dp(84),beside=low&&wide>=dp(112);int now=beside?2:low?1:0;
  if(getChildCount()==2&&shape!=now){
   shape=now;View icon=getChildAt(0);TextView name=(TextView)getChildAt(1);int line=Math.round(name.getPaint().getFontMetrics(null));
   setOrientation(beside?HORIZONTAL:VERTICAL);setGravity(Gravity.CENTER);setPadding(dp(low?8:12),dp(beside?6:low?4:10),dp(low?8:12),dp(beside?6:low?4:8));
   LayoutParams i=beside?new LayoutParams(dp(40),dp(40)):new LayoutParams(-1,0,1),n=beside?new LayoutParams(0,-1,1):new LayoutParams(-1,low?line+dp(4):Math.max(dp(27),line+dp(6)));
   if(beside)n.leftMargin=dp(8);icon.setLayoutParams(i);name.setLayoutParams(n);name.setMaxLines(beside?2:1);name.setGravity(beside?Gravity.START|Gravity.CENTER_VERTICAL:Gravity.CENTER);
  }
  super.onMeasure(w,h);
 }
}
