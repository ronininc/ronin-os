package org.ronininc.home;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import java.util.List;
import java.util.function.IntConsumer;

/** One-to-one drag of the actual neighboring views, not a post-release content swap. */
final class HomePager extends ViewGroup {
 private final IntConsumer listener;
 private final java.util.function.Consumer<Float> progress;
 private final int slop;
 private int selected, startPage, startScroll;
 private float x,y;
 private VelocityTracker velocity;
 private ValueAnimator animation;
 private boolean dragging,vertical;
 HomePager(Context c,List<View> pages,int initial,IntConsumer listener,java.util.function.Consumer<Float> progress){
   super(c);this.listener=listener;this.progress=progress;slop=ViewConfiguration.get(c).getScaledTouchSlop();
   setClipChildren(true);setClipToPadding(true);setWillNotDraw(true);
   for(View page:pages)addView(page,new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.MATCH_PARENT));
   selected=clamp(initial);
 }
 private int clamp(int p){return Math.max(0,Math.min(getChildCount()-1,p));}
 private int bound(int px){return Math.max(0,Math.min((getChildCount()-1)*getWidth(),px));}
 @Override protected void onMeasure(int w,int h){
   int width=MeasureSpec.getSize(w),height=MeasureSpec.getSize(h);setMeasuredDimension(width,height);
   int cw=MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),ch=MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY);
   for(int i=0;i<getChildCount();i++)getChildAt(i).measure(cw,ch);
 }
 @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
   int w=r-l,h=b-t;for(int i=0;i<getChildCount();i++)getChildAt(i).layout(i*w,0,(i+1)*w,h);
   if(changed&&!dragging)scrollTo(selected*w,0);updatePresentation();
 }
 int currentPage(){return selected;}
 /** A keyboard or controller that moves on to an app on another page brings that page along. */
 @Override public void requestChildFocus(View child,View focused){
   super.requestChildFocus(child,focused);int i=indexOfChild(child);if(i>=0&&i!=selected&&getWidth()>0&&!isInTouchMode())page(i,true);
 }
 /** Keys begin on the page in sight, not on the first one. */
 @Override protected boolean onRequestFocusInDescendants(int direction,android.graphics.Rect from){View shown=getChildAt(selected);return shown!=null&&shown.requestFocus(direction,from);}
 void page(int next,boolean animate){
   selected=clamp(next);listener.accept(selected);int target=selected*getWidth();
   View shown=getChildAt(selected);if(shown!=null&&hasFocus()&&!shown.hasFocus())shown.requestFocus();
   if(animation!=null)animation.cancel();
   if(!animate||getWidth()==0||!MotionFX.enabled(getContext())){scrollTo(target,0);return;}
   animation=ValueAnimator.ofInt(getScrollX(),target);animation.setDuration(MotionPolicy.settleMillis((float)Math.abs(target-getScrollX())/getWidth()));animation.setInterpolator(MotionFX.ease());
   animation.addUpdateListener(a->scrollTo((Integer)a.getAnimatedValue(),0));animation.start();
 }
 @Override protected void onScrollChanged(int l,int t,int oldl,int oldt){super.onScrollChanged(l,t,oldl,oldt);updatePresentation();}
 private void updatePresentation(){
   if(getWidth()==0)return;float position=(float)getScrollX()/getWidth();boolean motion=MotionFX.enabled(getContext());
   for(int i=0;i<getChildCount();i++){View child=getChildAt(i);float distance=i-position;float scale=motion?MotionPolicy.pageScale(distance):1f;child.setScaleX(scale);child.setScaleY(scale);child.setAlpha(motion?MotionPolicy.pageAlpha(distance):1f);}
   progress.accept(position);
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_DOWN){
     if(animation!=null)animation.cancel();x=e.getX();y=e.getY();startScroll=getScrollX();startPage=clamp(Math.round((float)startScroll/Math.max(1,getWidth())));
     dragging=false;vertical=false;if(velocity!=null)velocity.recycle();velocity=VelocityTracker.obtain();
   }
   if(velocity!=null)velocity.addMovement(e);
   boolean handled=super.dispatchTouchEvent(e);
   if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
     if(!dragging&&startScroll!=selected*getWidth())page(selected,true);
     if(velocity!=null){velocity.recycle();velocity=null;}
   }
   return handled;
 }
 @Override public boolean onInterceptTouchEvent(MotionEvent e){
   if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
     float dx=e.getX()-x,dy=e.getY()-y;
     if(!dragging&&Math.abs(dy)>slop&&Math.abs(dy)>Math.abs(dx)*1.4f)vertical=true;
     if(!vertical&&Math.abs(dx)>slop&&Math.abs(dx)>Math.abs(dy)){dragging=true;scrollTo(bound(startScroll-Math.round(dx)),0);return true;}
   }
   return dragging;
 }
 @Override public boolean onTouchEvent(MotionEvent e){
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_MOVE){
     float dx=e.getX()-x,dy=e.getY()-y;
     if(!dragging&&Math.abs(dy)>slop&&Math.abs(dy)>Math.abs(dx)*1.4f)vertical=true;
     if(!vertical&&(dragging||Math.abs(dx)>slop&&Math.abs(dx)>Math.abs(dy))){dragging=true;scrollTo(bound(startScroll-Math.round(dx)),0);}
     return true;
   }
   if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
     if(dragging){
       float dx=e.getX()-x,v=0;if(velocity!=null){velocity.computeCurrentVelocity(1000);v=velocity.getXVelocity();}
       int target=a==MotionEvent.ACTION_CANCEL?startPage:PageSnap.target(startPage,getChildCount(),dx,v,getWidth());
       dragging=false;page(target,true);
     }
     return true;
   }
   return true;
 }
}
