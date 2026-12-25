package org.ronininc.home;
import android.content.Context;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
final class FitTile extends LinearLayout {
 private FrameLayout frame;private ImageView icon;private TextView label;private int desired,fitted;private float nameSize;
 FitTile(Context c){super(c);setClipChildren(true);setClipToPadding(true);}
 void bind(FrameLayout f,ImageView i,TextView l,int size){frame=f;icon=i;label=l;desired=size;fitted=0;nameSize=l.getTextSize();}
 /** Large text: a long name gets smaller until its longest word fits, instead of ending as "Calend" over "ar". */
 private void fitName(int room){
  if(room<=0||room==fitted||label.getVisibility()==GONE)return;fitted=room;
  java.util.List<String> pieces=GridFit.pieces(label.getText().toString());float least=10.5f*getResources().getDisplayMetrics().density,widest=widest(pieces,nameSize),size=GridFit.name(nameSize,widest,room-1,least);
  // Letters are not exactly half as wide at half the size: take the last bit off by measuring again.
  while(size>least&&widest(pieces,size)>room-1)size=Math.max(least,size*.98f);
  label.setTextSize(TypedValue.COMPLEX_UNIT_PX,size);label.setMaxLines(widest(pieces,size)>room-1?1:2);
 }
 private float widest(java.util.List<String> pieces,float size){TextPaint p=new TextPaint(label.getPaint());p.setTextSize(size);float w=0;for(String piece:pieces)w=Math.max(w,p.measureText(piece));return w;}
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  if(frame!=null){
    int width=View.MeasureSpec.getSize(widthSpec),height=View.MeasureSpec.getSize(heightSpec);
    int labelH=label.getVisibility()==GONE?0:Math.max(0,label.getLayoutParams().height);
    int size=GridFit.icon(desired,width,height,getPaddingLeft()+getPaddingRight(),getPaddingTop()+getPaddingBottom(),labelH);
    frame.getLayoutParams().width=size;frame.getLayoutParams().height=size;
    icon.getLayoutParams().width=size;icon.getLayoutParams().height=size;
    fitName(width-getPaddingLeft()-getPaddingRight());
  }
  super.onMeasure(widthSpec,heightSpec);
 }
}
