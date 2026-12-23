package org.ronininc.home;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.view.View;
import android.view.animation.PathInterpolator;

/** Shared presentation layer. Press state uses native state changes, including cancellation. */
public final class MotionFX {
 private MotionFX(){}
 public static boolean enabled(Context c){
  return ValueAnimator.areAnimatorsEnabled()&&c.getSharedPreferences("appearance",0).getBoolean("motion",true);
 }
 public static PathInterpolator ease(){return new PathInterpolator(.18f,.78f,.22f,1f);}
 public static void press(View v,boolean key){
  if(!enabled(v.getContext())){v.setStateListAnimator(null);return;}
  StateListAnimator states=new StateListAnimator();
  states.addState(new int[]{android.R.attr.state_pressed,android.R.attr.state_enabled},
   animation(v,key?.95f:.965f,-1f,85));
  states.addState(new int[]{android.R.attr.state_focused,android.R.attr.state_enabled},
   animation(v,1.015f,2f,160));
  states.addState(new int[]{},animation(v,1f,0f,190));
  v.setStateListAnimator(states);
 }
 private static AnimatorSet animation(View v,float scale,float z,int ms){
  float den=v.getResources().getDisplayMetrics().density;
  AnimatorSet set=new AnimatorSet();
  set.playTogether(ObjectAnimator.ofFloat(v,View.SCALE_X,scale),
   ObjectAnimator.ofFloat(v,View.SCALE_Y,scale),
   ObjectAnimator.ofFloat(v,View.TRANSLATION_Z,z*den));
  set.setDuration(ms);set.setInterpolator(ease());return set;
 }
 public static void enter(View v,float shift){
  if(!enabled(v.getContext()))return;
  v.animate().cancel();v.setTranslationY(shift);v.setAlpha(.72f);
  v.animate().translationY(0).alpha(1f).setDuration(235).setInterpolator(ease()).start();
 }
 public static void settle(View v){
  v.animate().cancel();
  if(!enabled(v.getContext())){v.setTranslationY(0);v.setAlpha(1);return;}
  v.animate().translationY(0).alpha(1).setDuration(190).setInterpolator(ease()).start();
 }
 public static GradientDrawable glass(Context c,int radius,boolean light){
  float den=c.getResources().getDisplayMetrics().density;
  GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
    light?new int[]{0xfffcfcfc,0xffd4d4d4,0xffa9a9a9}:new int[]{0xa86b6b6b,0xcc282828,0xe3101010});
  d.setCornerRadius(radius*den);d.setStroke(Math.max(1,Math.round(den)),light?0xffeeeeee:0x66e3e3e3);return d;
 }
 public static RippleDrawable glassButton(Context c,int radius){
  GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);
  mask.setCornerRadius(radius*c.getResources().getDisplayMetrics().density);
  return new RippleDrawable(ColorStateList.valueOf(0x50ffffff),glass(c,radius,false),mask);
 }
}
