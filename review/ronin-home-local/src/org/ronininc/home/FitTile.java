package org.ronininc.home;
import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
final class FitTile extends LinearLayout {
 private FrameLayout frame;private ImageView icon;private TextView label;private int desired;
 FitTile(Context c){super(c);setClipChildren(true);setClipToPadding(true);}
 void bind(FrameLayout f,ImageView i,TextView l,int size){frame=f;icon=i;label=l;desired=size;}
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  if(frame!=null){
    int width=View.MeasureSpec.getSize(widthSpec),height=View.MeasureSpec.getSize(heightSpec);
    int labelH=label.getVisibility()==GONE?0:Math.max(0,label.getLayoutParams().height);
    int size=GridFit.icon(desired,width,height,getPaddingLeft()+getPaddingRight(),getPaddingTop()+getPaddingBottom(),labelH);
    frame.getLayoutParams().width=size;frame.getLayoutParams().height=size;
    icon.getLayoutParams().width=size;icon.getLayoutParams().height=size;
  }
  super.onMeasure(widthSpec,heightSpec);
 }
}
